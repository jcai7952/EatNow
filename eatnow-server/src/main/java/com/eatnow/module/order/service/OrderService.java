package com.eatnow.module.order.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.eatnow.common.BusinessException;
import com.eatnow.common.PageQuery;
import com.eatnow.common.PageResult;
import com.eatnow.common.enums.OrderStatus;
import com.eatnow.common.enums.OrderType;
import com.eatnow.common.enums.PayStatus;
import com.eatnow.config.AppProperties;
import com.eatnow.module.menu.entity.Dish;
import com.eatnow.module.menu.entity.Setmeal;
import com.eatnow.module.menu.service.DishService;
import com.eatnow.module.menu.service.SetmealService;
import com.eatnow.module.order.dto.OrderPageQuery;
import com.eatnow.module.order.dto.OrderSubmitDTO;
import com.eatnow.module.order.entity.OrderDetail;
import com.eatnow.module.order.entity.Orders;
import com.eatnow.module.order.mapper.OrderDetailMapper;
import com.eatnow.module.order.mapper.OrdersMapper;
import com.eatnow.module.order.payment.PayResult;
import com.eatnow.module.order.payment.PaymentService;
import com.eatnow.module.order.vo.OrderStatsVO;
import com.eatnow.module.order.vo.OrderVO;
import com.eatnow.module.shop.entity.ShopConfig;
import com.eatnow.module.shop.service.ShopService;
import com.eatnow.module.table.entity.DiningTable;
import com.eatnow.module.table.service.DiningTableService;
import com.eatnow.module.user.entity.AddressBook;
import com.eatnow.module.user.entity.AppUser;
import com.eatnow.module.user.service.AddressBookService;
import com.eatnow.module.user.service.AppUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 订单核心：提交 / 支付 / 取消 / 商家流转。
 * 所有状态流转都是 "WHERE id=? AND status IN(前置)" 的条件更新，影响行数≠1 视为状态已变更。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService extends ServiceImpl<OrdersMapper, Orders> {

    private static final DateTimeFormatter ORDER_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
    private static final String MSG_STATE_CHANGED = "订单状态已变更，请刷新后重试";

    private final OrderDetailMapper orderDetailMapper;
    private final DishService dishService;
    private final SetmealService setmealService;
    private final ShopService shopService;
    private final DiningTableService tableService;
    private final AddressBookService addressBookService;
    private final AppUserService appUserService;
    private final PickupCodeService pickupCodeService;
    private final PaymentService paymentService;
    private final AppProperties appProperties;

    // ------------------------------------------------------------------ 顾客端

    /** 提交订单：服务端重算价格、预扣库存、生成待支付订单 */
    @Transactional
    public Map<String, Object> submit(Long userId, OrderSubmitDTO dto) {
        ShopConfig shop = shopService.getConfig();
        if (!Integer.valueOf(1).equals(shop.getOpenStatus())) {
            throw new BusinessException("门店已打烊，暂不接单");
        }
        OrderType type = OrderType.of(dto.getOrderType());
        if (type == null) {
            throw new BusinessException("用餐方式不正确");
        }
        AppUser user = appUserService.requireById(userId);

        // 1. 明细：按库重算单价，校验在售
        List<Long> dishIds = dto.getItems().stream().map(OrderSubmitDTO.OrderItemDTO::getDishId).filter(Objects::nonNull).distinct().toList();
        List<Long> setmealIds = dto.getItems().stream().map(OrderSubmitDTO.OrderItemDTO::getSetmealId).filter(Objects::nonNull).distinct().toList();
        Map<Long, Dish> dishMap = dishService.mapByIds(dishIds);
        Map<Long, Setmeal> setmealMap = setmealService.mapByIds(setmealIds);

        List<OrderDetail> details = new ArrayList<>();
        BigDecimal amount = BigDecimal.ZERO;
        for (OrderSubmitDTO.OrderItemDTO item : dto.getItems()) {
            OrderDetail d = new OrderDetail();
            d.setNumber(item.getNumber());
            d.setFlavor(StrUtil.blankToDefault(item.getFlavor(), null));
            if (item.getDishId() != null) {
                Dish dish = dishMap.get(item.getDishId());
                if (dish == null) throw new BusinessException("菜品不存在或已下架");
                if (!Integer.valueOf(1).equals(dish.getStatus())) throw new BusinessException(dish.getName() + " 已停售");
                if (dish.getStock() != null && dish.getStock() < item.getNumber()) {
                    throw new BusinessException(dish.getName() + " 库存不足，仅剩 " + dish.getStock() + " 份");
                }
                d.setDishId(dish.getId());
                d.setName(dish.getName());
                d.setImage(dish.getImage());
                d.setUnitPrice(dish.getPrice());
            } else if (item.getSetmealId() != null) {
                Setmeal setmeal = setmealMap.get(item.getSetmealId());
                if (setmeal == null) throw new BusinessException("套餐不存在或已下架");
                if (!Integer.valueOf(1).equals(setmeal.getStatus())) throw new BusinessException(setmeal.getName() + " 已停售");
                d.setSetmealId(setmeal.getId());
                d.setName(setmeal.getName());
                d.setImage(setmeal.getImage());
                d.setUnitPrice(setmeal.getPrice());
            } else {
                throw new BusinessException("购物车项缺少菜品或套餐");
            }
            d.setTotalPrice(d.getUnitPrice().multiply(BigDecimal.valueOf(d.getNumber())));
            amount = amount.add(d.getTotalPrice());
            details.add(d);
        }

        // 2. 费用
        BigDecimal packingFee = type == OrderType.DINE_IN ? BigDecimal.ZERO : nvl(shop.getPackingFee());
        BigDecimal deliveryFee = type == OrderType.DELIVERY ? nvl(shop.getDeliveryFee()) : BigDecimal.ZERO;

        Orders order = new Orders();
        order.setOrderNo(genOrderNo());
        order.setUserId(userId);
        order.setOrderType(type.getCode());
        order.setStatus(OrderStatus.PENDING_PAYMENT.getCode());
        order.setPayStatus(PayStatus.UNPAID);
        order.setAmount(amount);
        order.setPackingFee(packingFee);
        order.setDeliveryFee(deliveryFee);
        order.setTotalAmount(amount.add(packingFee).add(deliveryFee));
        order.setRemark(StrUtil.blankToDefault(dto.getRemark(), null));
        order.setTablewareNumber(dto.getTablewareNumber());
        order.setExpectedTime(dto.getExpectedTime());
        order.setPhone(StrUtil.blankToDefault(dto.getPhone(), user.getPhone()));
        order.setConsignee(user.getNickname());

        // 3. 按类型校验
        switch (type) {
            case DINE_IN -> {
                if (dto.getTableId() == null) throw new BusinessException("请先扫描桌台二维码或选择桌号");
                DiningTable table = tableService.requireById(dto.getTableId());
                order.setTableId(table.getId());
                order.setTableNo(table.getTableNo());
            }
            case DELIVERY -> {
                if (dto.getAddressId() == null) throw new BusinessException("请选择收货地址");
                AddressBook address = addressBookService.requireOwned(dto.getAddressId(), userId);
                if (amount.compareTo(nvl(shop.getMinDeliveryAmount())) < 0) {
                    throw new BusinessException("外卖满 " + nvl(shop.getMinDeliveryAmount()).stripTrailingZeros().toPlainString() + " 元起送");
                }
                order.setAddressBookId(address.getId());
                order.setConsignee(address.getConsignee());
                order.setPhone(address.getPhone());
                order.setAddress(address.fullAddress());
            }
            case PICKUP -> {
                if (StrUtil.isBlank(order.getPhone())) throw new BusinessException("请填写联系电话");
            }
        }

        // 4. 预扣库存（限库存菜品）
        for (OrderDetail d : details) {
            if (d.getDishId() != null && !dishService.deductStock(d.getDishId(), d.getNumber())) {
                throw new BusinessException(d.getName() + " 库存不足");
            }
        }

        // 5. 落库
        save(order);
        for (OrderDetail d : details) {
            d.setOrderId(order.getId());
            orderDetailMapper.insert(d);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orderId", order.getId());
        result.put("orderNo", order.getOrderNo());
        result.put("totalAmount", order.getTotalAmount());
        result.put("payDeadline", payDeadline(order));
        return result;
    }

    /** 支付（模拟）：待支付 → 待接单，分配取餐号，销量累加，堂食桌台置为使用中 */
    @Transactional
    public Map<String, Object> pay(Long userId, Long orderId, String payMethod) {
        Orders order = requireOwned(orderId, userId);
        if (order.getPayStatus() == PayStatus.PAID) {
            return payResult(order); // 幂等
        }
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT.getCode()) {
            throw new BusinessException("订单当前状态不可支付");
        }
        if (LocalDateTime.now().isAfter(payDeadline(order))) {
            throw new BusinessException("订单已超时，请重新下单");
        }
        PayResult pr = paymentService.pay(order, StrUtil.blankToDefault(payMethod, paymentService.method()));
        if (!pr.isPaid()) {
            throw new BusinessException("支付未完成");
        }
        String pickupCode = pickupCodeService.next();
        LocalDateTime now = LocalDateTime.now();
        boolean ok = lambdaUpdate().eq(Orders::getId, orderId)
                .eq(Orders::getStatus, OrderStatus.PENDING_PAYMENT.getCode())
                .set(Orders::getStatus, OrderStatus.TO_BE_ACCEPTED.getCode())
                .set(Orders::getPayStatus, PayStatus.PAID)
                .set(Orders::getPayMethod, pr.getPayMethod())
                .set(Orders::getPayNo, pr.getPayNo())
                .set(Orders::getPayTime, now)
                .set(Orders::getPickupCode, pickupCode)
                .update();
        if (!ok) {
            Orders latest = getById(orderId);
            if (latest != null && latest.getPayStatus() == PayStatus.PAID) {
                return payResult(latest);
            }
            throw new BusinessException(MSG_STATE_CHANGED);
        }
        // 销量
        for (OrderDetail d : listDetails(orderId)) {
            if (d.getDishId() != null) dishService.increaseSales(d.getDishId(), d.getNumber());
            if (d.getSetmealId() != null) setmealService.increaseSales(d.getSetmealId(), d.getNumber());
        }
        // 桌台
        if (order.getOrderType() == OrderType.DINE_IN.getCode() && order.getTableId() != null) {
            tableService.markOccupied(order.getTableId());
        }
        return payResult(getById(orderId));
    }

    /** 顾客取消：待支付 / 待接单 可取消 */
    @Transactional
    public void cancelByUser(Long userId, Long orderId, String reason) {
        Orders order = requireOwned(orderId, userId);
        doCancel(order, StrUtil.blankToDefault(reason, "顾客取消"),
                List.of(OrderStatus.PENDING_PAYMENT.getCode(), OrderStatus.TO_BE_ACCEPTED.getCode()));
    }

    /** 顾客确认完成（已出餐 → 已完成） */
    @Transactional
    public void confirmByUser(Long userId, Long orderId) {
        Orders order = requireOwned(orderId, userId);
        transitionOrThrow(orderId, List.of(OrderStatus.READY.getCode()), OrderStatus.COMPLETED, "complete");
        afterFinished(order);
    }

    public PageResult<OrderVO> pageForUser(Long userId, List<Integer> statuses, PageQuery query) {
        LambdaQueryWrapper<Orders> wrapper = new LambdaQueryWrapper<Orders>()
                .eq(Orders::getUserId, userId)
                .in(statuses != null && !statuses.isEmpty(), Orders::getStatus, statuses)
                .orderByDesc(Orders::getCreateTime);
        Page<Orders> page = page(query.toPage(), wrapper);
        return PageResult.of(page.getTotal(), toVOs(page.getRecords()));
    }

    public OrderVO detailForUser(Long userId, Long orderId) {
        return toVO(requireOwned(orderId, userId));
    }

    // ------------------------------------------------------------------ 管理端

    public PageResult<OrderVO> pageForAdmin(OrderPageQuery q) {
        LambdaQueryWrapper<Orders> wrapper = new LambdaQueryWrapper<Orders>()
                .like(StrUtil.isNotBlank(q.getOrderNo()), Orders::getOrderNo, q.getOrderNo())
                .eq(q.getStatus() != null, Orders::getStatus, q.getStatus())
                .eq(q.getOrderType() != null, Orders::getOrderType, q.getOrderType())
                .like(StrUtil.isNotBlank(q.getPhone()), Orders::getPhone, q.getPhone())
                .ge(q.getBeginDate() != null, Orders::getCreateTime, q.getBeginDate() == null ? null : q.getBeginDate().atStartOfDay())
                .lt(q.getEndDate() != null, Orders::getCreateTime, q.getEndDate() == null ? null : q.getEndDate().plusDays(1).atStartOfDay())
                .orderByDesc(Orders::getCreateTime);
        Page<Orders> page = page(q.toPage(), wrapper);
        return PageResult.of(page.getTotal(), toVOs(page.getRecords()));
    }

    public OrderVO detail(Long orderId) {
        return toVO(requireById(orderId));
    }

    public OrderStatsVO stats() {
        return baseMapper.selectStats();
    }

    /** 后厨看板：待接单 + 制作中，按支付时间升序 */
    public List<OrderVO> kitchen() {
        List<Orders> list = lambdaQuery()
                .in(Orders::getStatus, List.of(OrderStatus.TO_BE_ACCEPTED.getCode(), OrderStatus.ACCEPTED.getCode()))
                .orderByAsc(Orders::getPayTime)
                .list();
        return toVOs(list);
    }

    /** 桌台当前账单：该桌今日堂食订单（不含未支付/已取消） */
    public List<OrderVO> listByTable(Long tableId) {
        List<Orders> list = lambdaQuery()
                .eq(Orders::getTableId, tableId)
                .eq(Orders::getOrderType, OrderType.DINE_IN.getCode())
                .in(Orders::getStatus, List.of(OrderStatus.TO_BE_ACCEPTED.getCode(), OrderStatus.ACCEPTED.getCode(),
                        OrderStatus.READY.getCode(), OrderStatus.COMPLETED.getCode()))
                .ge(Orders::getCreateTime, LocalDate.now().atStartOfDay())
                .orderByDesc(Orders::getCreateTime)
                .list();
        return toVOs(list);
    }

    @Transactional
    public void accept(Long orderId) {
        requireById(orderId);
        transitionOrThrow(orderId, List.of(OrderStatus.TO_BE_ACCEPTED.getCode()), OrderStatus.ACCEPTED, "accept");
    }

    @Transactional
    public void reject(Long orderId, String reason) {
        Orders order = requireById(orderId);
        doCancel(order, "商家拒单：" + StrUtil.blankToDefault(reason, "暂无法接单"), List.of(OrderStatus.TO_BE_ACCEPTED.getCode()));
    }

    /** 出餐 / 开始配送：制作中 → 已出餐 */
    @Transactional
    public void ready(Long orderId) {
        requireById(orderId);
        transitionOrThrow(orderId, List.of(OrderStatus.ACCEPTED.getCode()), OrderStatus.READY, "ready");
    }

    /** 完成：已出餐 → 已完成（堂食也允许从制作中直接完成） */
    @Transactional
    public void complete(Long orderId) {
        Orders order = requireById(orderId);
        List<Integer> from = order.getOrderType() == OrderType.DINE_IN.getCode()
                ? List.of(OrderStatus.ACCEPTED.getCode(), OrderStatus.READY.getCode())
                : List.of(OrderStatus.READY.getCode());
        transitionOrThrow(orderId, from, OrderStatus.COMPLETED, "complete");
        afterFinished(order);
    }

    @Transactional
    public void cancelByAdmin(Long orderId, String reason) {
        Orders order = requireById(orderId);
        doCancel(order, "商家取消：" + StrUtil.blankToDefault(reason, "无"),
                List.of(OrderStatus.PENDING_PAYMENT.getCode(), OrderStatus.TO_BE_ACCEPTED.getCode(),
                        OrderStatus.ACCEPTED.getCode(), OrderStatus.READY.getCode()));
    }

    /** 定时任务：超时未支付自动取消 */
    @Transactional
    public int cancelTimeoutOrders() {
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(appProperties.getOrder().getPayTimeoutMinutes());
        List<Orders> list = lambdaQuery()
                .eq(Orders::getStatus, OrderStatus.PENDING_PAYMENT.getCode())
                .lt(Orders::getCreateTime, deadline)
                .list();
        int count = 0;
        for (Orders order : list) {
            try {
                doCancel(order, "超时未支付自动取消", List.of(OrderStatus.PENDING_PAYMENT.getCode()));
                count++;
            } catch (BusinessException e) {
                log.debug("订单 {} 超时取消跳过：{}", order.getOrderNo(), e.getMessage());
            }
        }
        return count;
    }

    // ------------------------------------------------------------------ 内部

    private void doCancel(Orders order, String reason, List<Integer> allowedFrom) {
        boolean paid = order.getPayStatus() == PayStatus.PAID;
        boolean ok = lambdaUpdate().eq(Orders::getId, order.getId())
                .in(Orders::getStatus, allowedFrom)
                .set(Orders::getStatus, OrderStatus.CANCELLED.getCode())
                .set(Orders::getCancelReason, reason)
                .set(Orders::getCancelTime, LocalDateTime.now())
                .set(paid, Orders::getPayStatus, PayStatus.REFUNDED)
                .update();
        if (!ok) {
            throw new BusinessException("当前状态不可取消");
        }
        if (paid) {
            paymentService.refund(order, reason);
        }
        // 回补库存
        for (OrderDetail d : listDetails(order.getId())) {
            if (d.getDishId() != null) dishService.restoreStock(d.getDishId(), d.getNumber());
        }
        afterFinished(order);
    }

    /** 订单结束（完成/取消）后：堂食桌台若无进行中订单则置为待清理 */
    private void afterFinished(Orders order) {
        if (order.getOrderType() == OrderType.DINE_IN.getCode() && order.getTableId() != null) {
            tableService.markToCleanIfIdle(order.getTableId());
        }
    }

    private void transitionOrThrow(Long orderId, List<Integer> from, OrderStatus to, String timeField) {
        LocalDateTime now = LocalDateTime.now();
        var update = lambdaUpdate().eq(Orders::getId, orderId).in(Orders::getStatus, from)
                .set(Orders::getStatus, to.getCode());
        switch (timeField) {
            case "accept" -> update.set(Orders::getAcceptTime, now);
            case "ready" -> update.set(Orders::getReadyTime, now);
            case "complete" -> update.set(Orders::getCompleteTime, now);
            default -> { }
        }
        if (!update.update()) {
            throw new BusinessException(MSG_STATE_CHANGED);
        }
    }

    public Orders requireById(Long id) {
        Orders order = getById(id);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        return order;
    }

    private Orders requireOwned(Long orderId, Long userId) {
        Orders order = requireById(orderId);
        if (!order.getUserId().equals(userId)) {
            throw new BusinessException("订单不存在");
        }
        return order;
    }

    private List<OrderDetail> listDetails(Long orderId) {
        return orderDetailMapper.selectList(new LambdaQueryWrapper<OrderDetail>().eq(OrderDetail::getOrderId, orderId));
    }

    private Map<String, Object> payResult(Orders order) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("orderId", order.getId());
        r.put("payStatus", order.getPayStatus());
        r.put("status", order.getStatus());
        r.put("pickupCode", order.getPickupCode());
        return r;
    }

    private LocalDateTime payDeadline(Orders order) {
        LocalDateTime base = order.getCreateTime() == null ? LocalDateTime.now() : order.getCreateTime();
        return base.plusMinutes(appProperties.getOrder().getPayTimeoutMinutes());
    }

    private String genOrderNo() {
        return LocalDateTime.now().format(ORDER_NO_FMT) + RandomUtil.randomNumbers(3);
    }

    private static BigDecimal nvl(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    public OrderVO toVO(Orders order) {
        return toVOs(List.of(order)).get(0);
    }

    public List<OrderVO> toVOs(List<Orders> orders) {
        if (orders == null || orders.isEmpty()) return Collections.emptyList();
        List<Long> ids = orders.stream().map(Orders::getId).toList();
        Map<Long, List<OrderDetail>> detailMap = orderDetailMapper.selectList(
                        new LambdaQueryWrapper<OrderDetail>().in(OrderDetail::getOrderId, ids))
                .stream().collect(Collectors.groupingBy(OrderDetail::getOrderId));
        List<Long> userIds = orders.stream().map(Orders::getUserId).distinct().toList();
        Map<Long, String> nicknames = appUserService.listByIds(userIds).stream()
                .collect(Collectors.toMap(AppUser::getId, u -> StrUtil.blankToDefault(u.getNickname(), ""), (a, b) -> a));
        List<OrderVO> result = new ArrayList<>(orders.size());
        for (Orders o : orders) {
            OrderVO vo = BeanUtil.copyProperties(o, OrderVO.class);
            vo.setDetails(detailMap.getOrDefault(o.getId(), Collections.emptyList()));
            vo.setStatusLabel(OrderStatus.labelOf(o.getStatus(), o.getOrderType()));
            vo.setOrderTypeLabel(OrderType.labelOf(o.getOrderType()));
            vo.setUserNickname(nicknames.get(o.getUserId()));
            if (o.getStatus() != null && o.getStatus() == OrderStatus.PENDING_PAYMENT.getCode()) {
                vo.setPayDeadline(payDeadline(o));
            }
            result.add(vo);
        }
        return result;
    }
}
