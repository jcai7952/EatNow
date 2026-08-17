package com.eatnow.module.order.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.conditions.update.LambdaUpdateChainWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.eatnow.common.BusinessException;
import com.eatnow.common.GeoUtil;
import com.eatnow.common.LoginHelper;
import com.eatnow.common.PageQuery;
import com.eatnow.common.PageResult;
import com.eatnow.common.ShopContext;
import com.eatnow.common.enums.DeliveryStatus;
import com.eatnow.common.enums.OrderStatus;
import com.eatnow.common.enums.OrderType;
import com.eatnow.common.enums.PayStatus;
import com.eatnow.config.AppProperties;
import com.eatnow.module.cart.service.CartService;
import com.eatnow.module.coupon.service.CouponService;
import com.eatnow.module.coupon.service.PointsService;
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
import com.eatnow.module.order.payment.PaymentService;
import com.eatnow.module.order.vo.OrderStatsVO;
import com.eatnow.module.order.vo.OrderVO;
import com.eatnow.module.print.service.PrinterService;
import com.eatnow.module.push.PushService;
import com.eatnow.module.rider.entity.Rider;
import com.eatnow.module.rider.service.RiderService;
import com.eatnow.module.shop.entity.Shop;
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
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 订单核心：提交 / 支付 / 取消 / 商家流转 / 骑手配送。
 * 所有状态流转都是 "WHERE id=? AND status IN(前置)" 的条件更新，影响行数≠1 视为状态已变更。
 * 支付成功与每次流转后通过 WebSocket 推送（事务提交后执行）。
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
    private final CouponService couponService;
    private final PointsService pointsService;
    private final CartService cartService;
    private final RiderService riderService;
    private final PushService pushService;
    private final PrinterService printerService;
    private final AppProperties appProperties;

    // ------------------------------------------------------------------ 顾客端

    /** 提交订单：服务端重算价格、券/积分抵扣、配送范围校验、预扣库存、生成待支付订单、清空该门店购物车 */
    @Transactional
    public Map<String, Object> submit(Long userId, OrderSubmitDTO dto) {
        Shop shop = shopService.current();
        if (!Integer.valueOf(1).equals(shop.getStatus())) {
            throw new BusinessException("门店已停用");
        }
        if (!Integer.valueOf(1).equals(shop.getOpenStatus())) {
            throw new BusinessException("门店已打烊，暂不接单");
        }
        OrderType type = OrderType.of(dto.getOrderType());
        if (type == null) {
            throw new BusinessException("用餐方式不正确");
        }
        AppUser user = appUserService.requireById(userId);

        // 1. 明细：按库重算单价，校验在售且属于当前门店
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
                if (dish == null || !Objects.equals(dish.getShopId(), shop.getId())) throw new BusinessException("菜品不存在或不属于当前门店");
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
                if (setmeal == null || !Objects.equals(setmeal.getShopId(), shop.getId())) throw new BusinessException("套餐不存在或不属于当前门店");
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
        order.setId(IdWorker.getId());
        order.setShopId(shop.getId());
        order.setOrderNo(genOrderNo());
        order.setUserId(userId);
        order.setOrderType(type.getCode());
        order.setStatus(OrderStatus.PENDING_PAYMENT.getCode());
        order.setPayStatus(PayStatus.UNPAID);
        order.setAmount(amount);
        order.setPackingFee(packingFee);
        order.setDeliveryFee(deliveryFee);
        order.setRemark(StrUtil.blankToDefault(dto.getRemark(), null));
        order.setTablewareNumber(dto.getTablewareNumber());
        order.setExpectedTime(dto.getExpectedTime());
        order.setPhone(StrUtil.blankToDefault(dto.getPhone(), user.getPhone()));
        order.setConsignee(user.getNickname());
        order.setReviewed(0);
        order.setDeliveryStatus(DeliveryStatus.UNASSIGNED);

        // 3. 按类型校验
        switch (type) {
            case DINE_IN -> {
                if (dto.getTableId() == null) throw new BusinessException("请先扫描桌台二维码或选择桌号");
                DiningTable table = tableService.requireById(dto.getTableId());
                if (!Objects.equals(table.getShopId(), shop.getId())) throw new BusinessException("桌台不属于当前门店，请重新扫码");
                order.setTableId(table.getId());
                order.setTableNo(table.getTableNo());
            }
            case DELIVERY -> {
                if (dto.getAddressId() == null) throw new BusinessException("请选择收货地址");
                AddressBook address = addressBookService.requireOwned(dto.getAddressId(), userId);
                if (amount.compareTo(nvl(shop.getMinDeliveryAmount())) < 0) {
                    throw new BusinessException("外卖满 " + nvl(shop.getMinDeliveryAmount()).stripTrailingZeros().toPlainString() + " 元起送");
                }
                checkDeliveryRange(shop, address);
                order.setAddressBookId(address.getId());
                order.setConsignee(address.getConsignee());
                order.setPhone(address.getPhone());
                order.setAddress(address.fullAddress());
            }
            case PICKUP -> {
                if (StrUtil.isBlank(order.getPhone())) throw new BusinessException("请填写联系电话");
            }
        }

        // 4. 优惠券 / 积分抵扣
        BigDecimal couponAmount = BigDecimal.ZERO;
        if (dto.getUserCouponId() != null) {
            couponAmount = couponService.lock(userId, dto.getUserCouponId(), amount, order.getId());
            order.setUserCouponId(dto.getUserCouponId());
        }
        int pointsUsed = 0;
        BigDecimal pointsAmount = BigDecimal.ZERO;
        if (dto.getUsePoints() != null && dto.getUsePoints() > 0) {
            pointsUsed = Math.min(dto.getUsePoints(), pointsService.maxUsable(userId, amount));
            pointsAmount = pointsService.toAmount(pointsUsed);
            if (pointsUsed > 0) {
                pointsService.deduct(userId, pointsUsed, order.getId());
            }
        }
        order.setCouponAmount(couponAmount);
        order.setPointsUsed(pointsUsed);
        order.setPointsAmount(pointsAmount);
        BigDecimal total = amount.add(packingFee).add(deliveryFee).subtract(couponAmount).subtract(pointsAmount);
        order.setTotalAmount(total.max(BigDecimal.ZERO));

        // 5. 预扣库存（限库存菜品）
        for (OrderDetail d : details) {
            if (d.getDishId() != null && !dishService.deductStock(d.getDishId(), d.getNumber())) {
                throw new BusinessException(d.getName() + " 库存不足");
            }
        }

        // 6. 落库 + 清空该门店购物车
        save(order);
        for (OrderDetail d : details) {
            d.setOrderId(order.getId());
            orderDetailMapper.insert(d);
        }
        cartService.clearForShop(userId, shop.getId());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orderId", order.getId());
        result.put("orderNo", order.getOrderNo());
        result.put("amount", order.getAmount());
        result.put("packingFee", order.getPackingFee());
        result.put("deliveryFee", order.getDeliveryFee());
        result.put("couponAmount", order.getCouponAmount());
        result.put("pointsUsed", order.getPointsUsed());
        result.put("pointsAmount", order.getPointsAmount());
        result.put("totalAmount", order.getTotalAmount());
        result.put("payDeadline", payDeadline(order));
        return result;
    }

    /**
     * 支付：mock → 同步置已支付（待支付 → 待接单，分配取餐号，销量累加，堂食桌台使用中，得积分，推送，打印）；
     * wechat → 返回 JSAPI 参数，订单仍待支付，由回调置已支付。
     */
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
        // 0 元单无需走支付渠道
        if (order.getTotalAmount() == null || order.getTotalAmount().signum() <= 0) {
            markPaid(order, "FREE" + order.getOrderNo(), "free");
            return payResult(getById(orderId));
        }
        AppUser user = appUserService.requireById(userId);
        Map<String, Object> pre = paymentService.prepay(order, user.getOpenid());
        if (!Boolean.TRUE.equals(pre.get("paid"))) {
            // 异步渠道：返回拉起支付参数，等待回调
            Map<String, Object> r = new LinkedHashMap<>(pre);
            r.put("orderId", order.getId());
            r.put("orderNo", order.getOrderNo());
            r.put("payStatus", order.getPayStatus());
            r.put("status", order.getStatus());
            r.put("totalAmount", order.getTotalAmount());
            return r;
        }
        markPaid(order, String.valueOf(pre.get("payNo")), paymentService.provider());
        return payResult(getById(orderId));
    }

    /** 支付回调：按订单号置已支付（幂等） */
    @Transactional
    public void markPaidByNotify(String outTradeNo, String transactionId) {
        Orders order = lambdaQuery().eq(Orders::getOrderNo, outTradeNo).one();
        if (order == null) {
            log.warn("[PAY] 回调订单不存在 {}", outTradeNo);
            return;
        }
        if (order.getPayStatus() == PayStatus.PAID) {
            return;
        }
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT.getCode()) {
            // 已被取消（如超时）却收到支付成功：原路退款
            log.warn("[PAY] 订单 {} 已非待支付状态({})，收到支付成功回调，执行退款", outTradeNo, order.getStatus());
            order.setPayNo(transactionId);
            paymentService.refund(order);
            lambdaUpdate().eq(Orders::getId, order.getId()).set(Orders::getPayNo, transactionId)
                    .set(Orders::getPayMethod, paymentService.provider()).set(Orders::getPayStatus, PayStatus.REFUNDED).update();
            return;
        }
        markPaid(order, transactionId, paymentService.provider());
    }

    /** 退款回调兜底：已取消订单置为已退款 */
    public void markRefundedByNotify(String outTradeNo) {
        lambdaUpdate().eq(Orders::getOrderNo, outTradeNo)
                .eq(Orders::getStatus, OrderStatus.CANCELLED.getCode())
                .ne(Orders::getPayStatus, PayStatus.REFUNDED)
                .set(Orders::getPayStatus, PayStatus.REFUNDED).update();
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
        LambdaUpdateChainWrapper<Orders> u = lambdaUpdate().eq(Orders::getId, orderId)
                .eq(Orders::getStatus, OrderStatus.READY.getCode())
                .set(Orders::getStatus, OrderStatus.COMPLETED.getCode())
                .set(Orders::getCompleteTime, LocalDateTime.now());
        if (order.getOrderType() == OrderType.DELIVERY.getCode()) {
            u.set(Orders::getDeliveryStatus, DeliveryStatus.DELIVERED).set(Orders::getDeliverTime, LocalDateTime.now());
        }
        if (!u.update()) {
            throw new BusinessException(MSG_STATE_CHANGED);
        }
        afterFinished(order);
        pushStatus(orderId);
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

    // ------------------------------------------------------------------ 管理端（当前门店）

    public PageResult<OrderVO> pageForAdmin(OrderPageQuery q) {
        LambdaQueryWrapper<Orders> wrapper = new LambdaQueryWrapper<Orders>()
                .eq(Orders::getShopId, ShopContext.get())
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
        return toVO(requireForAdmin(orderId));
    }

    public OrderStatsVO stats() {
        return baseMapper.selectStats(ShopContext.get());
    }

    /** 后厨看板：待接单 + 制作中，按支付时间升序 */
    public List<OrderVO> kitchen() {
        List<Orders> list = lambdaQuery()
                .eq(Orders::getShopId, ShopContext.get())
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
        requireForAdmin(orderId);
        transitionOrThrow(orderId, List.of(OrderStatus.TO_BE_ACCEPTED.getCode()), OrderStatus.ACCEPTED, "accept");
        pushStatus(orderId);
    }

    @Transactional
    public void reject(Long orderId, String reason) {
        Orders order = requireForAdmin(orderId);
        doCancel(order, "商家拒单：" + StrUtil.blankToDefault(reason, "暂无法接单"), List.of(OrderStatus.TO_BE_ACCEPTED.getCode()));
    }

    /** 出餐 / 开始配送：制作中 → 已出餐 */
    @Transactional
    public void ready(Long orderId) {
        requireForAdmin(orderId);
        transitionOrThrow(orderId, List.of(OrderStatus.ACCEPTED.getCode()), OrderStatus.READY, "ready");
        pushStatus(orderId);
    }

    /** 完成：已出餐 → 已完成（堂食也允许从制作中直接完成；外卖同时置已送达） */
    @Transactional
    public void complete(Long orderId) {
        Orders order = requireForAdmin(orderId);
        List<Integer> from = order.getOrderType() == OrderType.DINE_IN.getCode()
                ? List.of(OrderStatus.ACCEPTED.getCode(), OrderStatus.READY.getCode())
                : List.of(OrderStatus.READY.getCode());
        LocalDateTime now = LocalDateTime.now();
        LambdaUpdateChainWrapper<Orders> u = lambdaUpdate().eq(Orders::getId, orderId).in(Orders::getStatus, from)
                .set(Orders::getStatus, OrderStatus.COMPLETED.getCode())
                .set(Orders::getCompleteTime, now);
        if (order.getOrderType() == OrderType.DELIVERY.getCode()) {
            u.set(Orders::getDeliveryStatus, DeliveryStatus.DELIVERED).set(Orders::getDeliverTime, now);
        }
        if (!u.update()) {
            throw new BusinessException(MSG_STATE_CHANGED);
        }
        afterFinished(order);
        pushStatus(orderId);
    }

    @Transactional
    public void cancelByAdmin(Long orderId, String reason) {
        Orders order = requireForAdmin(orderId);
        doCancel(order, "商家取消：" + StrUtil.blankToDefault(reason, "无"),
                List.of(OrderStatus.PENDING_PAYMENT.getCode(), OrderStatus.TO_BE_ACCEPTED.getCode(),
                        OrderStatus.ACCEPTED.getCode(), OrderStatus.READY.getCode()));
    }

    /** 派单：外卖单 delivery_status 0/1 → 1 并写骑手 */
    @Transactional
    public void assign(Long orderId, Long riderId) {
        Orders order = requireForAdmin(orderId);
        if (order.getOrderType() != OrderType.DELIVERY.getCode()) {
            throw new BusinessException("仅外卖订单可派单");
        }
        Rider rider = riderService.requireById(riderId);
        if (!Integer.valueOf(1).equals(rider.getStatus())) throw new BusinessException("骑手已禁用");
        if (!Objects.equals(rider.getShopId(), order.getShopId())) throw new BusinessException("骑手不属于该订单门店");
        boolean ok = lambdaUpdate().eq(Orders::getId, orderId)
                .in(Orders::getStatus, List.of(OrderStatus.TO_BE_ACCEPTED.getCode(), OrderStatus.ACCEPTED.getCode(), OrderStatus.READY.getCode()))
                .in(Orders::getDeliveryStatus, List.of(DeliveryStatus.UNASSIGNED, DeliveryStatus.ASSIGNED))
                .set(Orders::getDeliveryStatus, DeliveryStatus.ASSIGNED)
                .set(Orders::getRiderId, rider.getId())
                .set(Orders::getRiderName, rider.getName())
                .set(Orders::getAssignTime, LocalDateTime.now())
                .update();
        if (!ok) {
            throw new BusinessException("当前订单状态不可派单");
        }
        pushStatus(orderId);
    }

    /** 重打小票（异步） */
    public void reprint(Long orderId) {
        Orders order = requireForAdmin(orderId);
        printerService.printOrder(order.getId());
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

    // ------------------------------------------------------------------ 骑手端

    /** 骑手订单：pool 本店待抢单 / mine 我的配送中 / done 我已送达 */
    public PageResult<OrderVO> riderOrders(Long riderId, String tab, PageQuery query) {
        Rider rider = riderService.requireById(riderId);
        LambdaQueryWrapper<Orders> w = new LambdaQueryWrapper<Orders>().eq(Orders::getOrderType, OrderType.DELIVERY.getCode());
        switch (StrUtil.blankToDefault(tab, "pool")) {
            case "mine" -> w.eq(Orders::getRiderId, riderId)
                    .in(Orders::getDeliveryStatus, List.of(DeliveryStatus.ASSIGNED, DeliveryStatus.DELIVERING))
                    .orderByDesc(Orders::getAssignTime);
            case "done" -> w.eq(Orders::getRiderId, riderId)
                    .eq(Orders::getDeliveryStatus, DeliveryStatus.DELIVERED)
                    .orderByDesc(Orders::getDeliverTime);
            default -> w.eq(Orders::getShopId, rider.getShopId())
                    .in(Orders::getStatus, List.of(OrderStatus.ACCEPTED.getCode(), OrderStatus.READY.getCode()))
                    .eq(Orders::getDeliveryStatus, DeliveryStatus.UNASSIGNED)
                    .orderByAsc(Orders::getPayTime);
        }
        Page<Orders> page = page(query.toPage(), w);
        return PageResult.of(page.getTotal(), toVOs(page.getRecords()));
    }

    /** 骑手统计 → {todayDelivered, todayAmount, doing} */
    public Map<String, Object> riderStats(Long riderId) {
        Map<String, Object> raw = baseMapper.selectRiderStats(riderId, LocalDate.now().atStartOfDay());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("todayDelivered", raw == null ? 0 : ((Number) raw.getOrDefault("todayDelivered", 0)).intValue());
        Object amt = raw == null ? null : raw.get("todayAmount");
        m.put("todayAmount", amt == null ? BigDecimal.ZERO : new BigDecimal(amt.toString()));
        m.put("doing", raw == null ? 0 : ((Number) raw.getOrDefault("doing", 0)).intValue());
        return m;
    }

    /** 抢单：delivery_status 0 → 1 */
    @Transactional
    public void grab(Long riderId, Long orderId) {
        Rider rider = requireActiveRider(riderId);
        Orders order = requireById(orderId);
        if (order.getOrderType() != OrderType.DELIVERY.getCode()) throw new BusinessException("非外卖订单");
        if (!Objects.equals(order.getShopId(), rider.getShopId())) throw new BusinessException("该订单不属于您所在门店");
        boolean ok = lambdaUpdate().eq(Orders::getId, orderId)
                .in(Orders::getStatus, List.of(OrderStatus.ACCEPTED.getCode(), OrderStatus.READY.getCode()))
                .eq(Orders::getDeliveryStatus, DeliveryStatus.UNASSIGNED)
                .set(Orders::getDeliveryStatus, DeliveryStatus.ASSIGNED)
                .set(Orders::getRiderId, rider.getId())
                .set(Orders::getRiderName, rider.getName())
                .set(Orders::getAssignTime, LocalDateTime.now())
                .update();
        if (!ok) throw new BusinessException("订单已被接走或状态已变更");
        pushStatus(orderId);
    }

    /** 取餐：delivery_status 1 → 2（须订单已出餐 status=4） */
    @Transactional
    public void pickup(Long riderId, Long orderId) {
        requireActiveRider(riderId);
        Orders order = requireById(orderId);
        if (!Objects.equals(order.getRiderId(), riderId)) throw new BusinessException("该订单未派给您");
        boolean ok = lambdaUpdate().eq(Orders::getId, orderId)
                .eq(Orders::getRiderId, riderId)
                .eq(Orders::getStatus, OrderStatus.READY.getCode())
                .eq(Orders::getDeliveryStatus, DeliveryStatus.ASSIGNED)
                .set(Orders::getDeliveryStatus, DeliveryStatus.DELIVERING)
                .set(Orders::getPickupTime, LocalDateTime.now())
                .update();
        if (!ok) {
            if (order.getStatus() != OrderStatus.READY.getCode()) throw new BusinessException("商家尚未出餐，暂不能取餐");
            throw new BusinessException(MSG_STATE_CHANGED);
        }
        pushStatus(orderId);
    }

    /** 送达：delivery_status 2 → 3，同时订单 4 → 5 已完成 */
    @Transactional
    public void deliver(Long riderId, Long orderId) {
        requireActiveRider(riderId);
        Orders order = requireById(orderId);
        if (!Objects.equals(order.getRiderId(), riderId)) throw new BusinessException("该订单未派给您");
        LocalDateTime now = LocalDateTime.now();
        boolean ok = lambdaUpdate().eq(Orders::getId, orderId)
                .eq(Orders::getRiderId, riderId)
                .eq(Orders::getStatus, OrderStatus.READY.getCode())
                .eq(Orders::getDeliveryStatus, DeliveryStatus.DELIVERING)
                .set(Orders::getDeliveryStatus, DeliveryStatus.DELIVERED)
                .set(Orders::getDeliverTime, now)
                .set(Orders::getStatus, OrderStatus.COMPLETED.getCode())
                .set(Orders::getCompleteTime, now)
                .update();
        if (!ok) throw new BusinessException(MSG_STATE_CHANGED);
        pushStatus(orderId);
    }

    // ------------------------------------------------------------------ 内部

    /** 置已支付并执行支付成功后续（取餐号 / 销量 / 桌台 / 积分 / 推送 / 打印） */
    private void markPaid(Orders order, String payNo, String payMethod) {
        String pickupCode = pickupCodeService.next();
        LocalDateTime now = LocalDateTime.now();
        boolean ok = lambdaUpdate().eq(Orders::getId, order.getId())
                .eq(Orders::getStatus, OrderStatus.PENDING_PAYMENT.getCode())
                .set(Orders::getStatus, OrderStatus.TO_BE_ACCEPTED.getCode())
                .set(Orders::getPayStatus, PayStatus.PAID)
                .set(Orders::getPayMethod, payMethod)
                .set(Orders::getPayNo, payNo)
                .set(Orders::getPayTime, now)
                .set(Orders::getPickupCode, pickupCode)
                .update();
        if (!ok) {
            Orders latest = getById(order.getId());
            if (latest != null && latest.getPayStatus() == PayStatus.PAID) {
                return; // 并发下已被置为已支付
            }
            throw new BusinessException(MSG_STATE_CHANGED);
        }
        // 销量
        for (OrderDetail d : listDetails(order.getId())) {
            if (d.getDishId() != null) dishService.increaseSales(d.getDishId(), d.getNumber());
            if (d.getSetmealId() != null) setmealService.increaseSales(d.getSetmealId(), d.getNumber());
        }
        // 桌台
        if (order.getOrderType() == OrderType.DINE_IN.getCode() && order.getTableId() != null) {
            tableService.markOccupied(order.getTableId());
        }
        // 积分：floor(实付 × earnRate)
        pointsService.earn(order.getUserId(), order.getTotalAmount(), order.getId());
        // 推送 + 打印（事务提交后）
        Long orderId = order.getId();
        boolean autoPrint = appProperties.getPrinter().isAutoPrint();
        afterCommit(() -> {
            Orders paid = getById(orderId);
            if (paid == null) return;
            pushService.orderEvent(paid, PushService.EVENT_NEW, true, false);
            pushService.orderEvent(paid, PushService.EVENT_STATUS, false, true);
            if (autoPrint) {
                try {
                    printerService.printOrder(orderId);
                } catch (Exception e) {
                    log.warn("[PRINT] 触发打印失败 {}: {}", orderId, e.getMessage());
                }
            }
        });
    }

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
        // 退券 + 退回抵扣积分
        couponService.release(order.getId());
        pointsService.refundOnCancel(order.getUserId(), order.getId());
        if (paid) {
            paymentService.refund(order);
            pointsService.revokeOnRefund(order.getUserId(), order.getId());
        }
        // 回补库存
        for (OrderDetail d : listDetails(order.getId())) {
            if (d.getDishId() != null) dishService.restoreStock(d.getDishId(), d.getNumber());
        }
        afterFinished(order);
        pushStatus(order.getId());
    }

    /** 订单结束（完成/取消）后：堂食桌台若无进行中订单则置为待清理 */
    private void afterFinished(Orders order) {
        if (order.getOrderType() == OrderType.DINE_IN.getCode() && order.getTableId() != null) {
            tableService.markToCleanIfIdle(order.getTableId());
        }
    }

    private void transitionOrThrow(Long orderId, List<Integer> from, OrderStatus to, String timeField) {
        LocalDateTime now = LocalDateTime.now();
        LambdaUpdateChainWrapper<Orders> update = lambdaUpdate().eq(Orders::getId, orderId).in(Orders::getStatus, from)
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

    /** 状态流转后推送（事务提交后，管理端 + 顾客） */
    private void pushStatus(Long orderId) {
        afterCommit(() -> {
            Orders latest = getById(orderId);
            if (latest != null) {
                pushService.orderEvent(latest, PushService.EVENT_STATUS);
            }
        });
    }

    /** 事务提交后执行；无事务时立即执行 */
    private static void afterCommit(Runnable task) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }

    /** 外卖配送范围：门店与地址均有坐标时按 Haversine 校验 */
    private static void checkDeliveryRange(Shop shop, AddressBook address) {
        Double dist = GeoUtil.distanceKm(shop.getLatitude(), shop.getLongitude(), address.getLatitude(), address.getLongitude());
        if (dist == null || shop.getDeliveryRangeKm() == null) {
            return;
        }
        if (BigDecimal.valueOf(dist).compareTo(shop.getDeliveryRangeKm()) > 0) {
            throw new BusinessException(String.format("超出配送范围（距离 %.1f km，配送范围 %s km）",
                    dist, shop.getDeliveryRangeKm().stripTrailingZeros().toPlainString()));
        }
    }

    private Rider requireActiveRider(Long riderId) {
        Rider rider = riderService.requireById(riderId);
        if (!Integer.valueOf(1).equals(rider.getStatus())) {
            throw new BusinessException("骑手账号已被禁用");
        }
        return rider;
    }

    public Orders requireById(Long id) {
        Orders order = id == null ? null : getById(id);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        return order;
    }

    /** 管理端取订单：非 SUPER 只能操作本店订单 */
    private Orders requireForAdmin(Long orderId) {
        Orders order = requireById(orderId);
        if (!LoginHelper.isSuper() && !Objects.equals(order.getShopId(), ShopContext.get())) {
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
        r.put("provider", paymentService.provider());
        r.put("paid", order.getPayStatus() == PayStatus.PAID);
        r.put("orderId", order.getId());
        r.put("orderNo", order.getOrderNo());
        r.put("payStatus", order.getPayStatus());
        r.put("status", order.getStatus());
        r.put("pickupCode", order.getPickupCode());
        r.put("totalAmount", order.getTotalAmount());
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
        List<Long> riderIds = orders.stream().map(Orders::getRiderId).filter(Objects::nonNull).distinct().toList();
        Map<Long, Rider> riders = riderIds.isEmpty() ? Collections.emptyMap()
                : riderService.listByIds(riderIds).stream().collect(Collectors.toMap(Rider::getId, r -> r, (a, b) -> a));
        List<Long> shopIds = orders.stream().map(Orders::getShopId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> shopNames = shopIds.isEmpty() ? Collections.emptyMap()
                : shopService.listByIds(shopIds).stream().collect(Collectors.toMap(Shop::getId, Shop::getName, (a, b) -> a));
        List<OrderVO> result = new ArrayList<>(orders.size());
        for (Orders o : orders) {
            OrderVO vo = BeanUtil.copyProperties(o, OrderVO.class);
            vo.setDetails(detailMap.getOrDefault(o.getId(), Collections.emptyList()));
            vo.setStatusLabel(OrderStatus.labelOf(o.getStatus(), o.getOrderType(), o.getDeliveryStatus()));
            vo.setOrderTypeLabel(OrderType.labelOf(o.getOrderType()));
            vo.setDeliveryStatusLabel(o.getOrderType() != null && o.getOrderType() == OrderType.DELIVERY.getCode()
                    ? DeliveryStatus.labelOf(o.getDeliveryStatus()) : null);
            vo.setUserNickname(nicknames.get(o.getUserId()));
            vo.setShopName(shopNames.get(o.getShopId()));
            if (o.getRiderId() != null) {
                Rider r = riders.get(o.getRiderId());
                if (r != null) {
                    vo.setRiderPhone(r.getPhone());
                    if (StrUtil.isBlank(vo.getRiderName())) vo.setRiderName(r.getName());
                }
            }
            if (o.getStatus() != null && o.getStatus() == OrderStatus.PENDING_PAYMENT.getCode()) {
                vo.setPayDeadline(payDeadline(o));
            }
            result.add(vo);
        }
        return result;
    }
}
