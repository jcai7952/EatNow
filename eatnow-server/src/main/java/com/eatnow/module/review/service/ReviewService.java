package com.eatnow.module.review.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.eatnow.common.BusinessException;
import com.eatnow.common.LoginHelper;
import com.eatnow.common.PageQuery;
import com.eatnow.common.PageResult;
import com.eatnow.common.ShopContext;
import com.eatnow.common.enums.OrderStatus;
import com.eatnow.common.enums.OrderType;
import com.eatnow.module.coupon.service.PointsService;
import com.eatnow.module.order.entity.OrderDetail;
import com.eatnow.module.order.entity.Orders;
import com.eatnow.module.order.mapper.OrderDetailMapper;
import com.eatnow.module.order.mapper.OrdersMapper;
import com.eatnow.module.review.dto.ReviewDTO;
import com.eatnow.module.review.entity.OrderReview;
import com.eatnow.module.review.mapper.OrderReviewMapper;
import com.eatnow.module.shop.entity.Shop;
import com.eatnow.module.shop.mapper.ShopMapper;
import com.eatnow.module.user.entity.AppUser;
import com.eatnow.module.user.mapper.AppUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 订单评价 */
@Service
@RequiredArgsConstructor
public class ReviewService extends ServiceImpl<OrderReviewMapper, OrderReview> {

    private final OrdersMapper ordersMapper;
    private final OrderDetailMapper orderDetailMapper;
    private final AppUserMapper appUserMapper;
    private final ShopMapper shopMapper;
    private final PointsService pointsService;

    // ------------------------------------------------------------------ 顾客端

    /** 提交评价：订单须已完成、本人、未评价；成功后 reviewed=1 并奖励积分 */
    @Transactional
    public OrderReview create(Long userId, ReviewDTO dto) {
        Orders order = ordersMapper.selectById(dto.getOrderId());
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException("订单不存在");
        }
        if (order.getStatus() == null || order.getStatus() != OrderStatus.COMPLETED.getCode()) {
            throw new BusinessException("订单完成后才能评价");
        }
        if (Integer.valueOf(1).equals(order.getReviewed())) {
            throw new BusinessException("该订单已评价");
        }
        // 条件更新防止重复评价
        int rows = ordersMapper.update(null, new LambdaUpdateWrapper<Orders>()
                .eq(Orders::getId, order.getId()).eq(Orders::getReviewed, 0)
                .set(Orders::getReviewed, 1));
        if (rows != 1) {
            throw new BusinessException("该订单已评价");
        }
        OrderReview review = new OrderReview();
        review.setOrderId(order.getId());
        review.setUserId(userId);
        review.setShopId(order.getShopId());
        review.setRating(dto.getRating());
        review.setContent(StrUtil.blankToDefault(dto.getContent(), null));
        review.setImages(dto.getImages() == null ? Collections.emptyList()
                : dto.getImages().stream().filter(StrUtil::isNotBlank).collect(Collectors.toList()));
        review.setStatus(1);
        save(review);
        pointsService.reward(userId, order.getId());
        fill(List.of(review), false);
        return review;
    }

    /** 我的某订单评价（未评价返回 null） */
    public OrderReview getByOrder(Long userId, Long orderId) {
        OrderReview review = getOne(new LambdaQueryWrapper<OrderReview>().eq(OrderReview::getOrderId, orderId), false);
        if (review == null) return null;
        if (!review.getUserId().equals(userId)) throw new BusinessException("评价不存在");
        fill(List.of(review), false);
        return review;
    }

    /** 门店公开评价列表（status 1，昵称脱敏） */
    public PageResult<OrderReview> listPublic(PageQuery query) {
        Page<OrderReview> page = page(query.toPage(), new LambdaQueryWrapper<OrderReview>()
                .eq(OrderReview::getShopId, ShopContext.get())
                .eq(OrderReview::getStatus, 1)
                .orderByDesc(OrderReview::getCreateTime));
        fill(page.getRecords(), true);
        return PageResult.of(page);
    }

    // ------------------------------------------------------------------ 管理端

    public PageResult<OrderReview> adminPage(PageQuery query, Integer rating) {
        Page<OrderReview> page = page(query.toPage(), new LambdaQueryWrapper<OrderReview>()
                .eq(OrderReview::getShopId, ShopContext.get())
                .eq(rating != null, OrderReview::getRating, rating)
                .orderByDesc(OrderReview::getCreateTime));
        fill(page.getRecords(), false);
        return PageResult.of(page);
    }

    public void reply(Long id, String reply) {
        if (StrUtil.isBlank(reply)) throw new BusinessException("回复内容不能为空");
        OrderReview review = requireInShop(id);
        review.setReply(reply.trim());
        review.setReplyTime(LocalDateTime.now());
        updateById(review);
    }

    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) throw new BusinessException("状态参数错误");
        OrderReview review = requireInShop(id);
        review.setStatus(status);
        updateById(review);
    }

    public OrderReview requireById(Long id) {
        OrderReview review = id == null ? null : getById(id);
        if (review == null) throw new BusinessException("评价不存在");
        return review;
    }

    private OrderReview requireInShop(Long id) {
        OrderReview review = requireById(id);
        if (!LoginHelper.isSuper() && !Objects.equals(review.getShopId(), ShopContext.get())) {
            throw new BusinessException("评价不存在");
        }
        return review;
    }

    // ------------------------------------------------------------------ 内部

    /** 填充用户 / 订单 / 门店展示信息 */
    private void fill(List<OrderReview> list, boolean maskUser) {
        if (list == null || list.isEmpty()) return;
        List<Long> userIds = list.stream().map(OrderReview::getUserId).distinct().toList();
        Map<Long, AppUser> users = appUserMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(AppUser::getId, Function.identity()));
        List<Long> orderIds = list.stream().map(OrderReview::getOrderId).distinct().toList();
        Map<Long, Orders> orders = ordersMapper.selectBatchIds(orderIds).stream()
                .collect(Collectors.toMap(Orders::getId, Function.identity()));
        Map<Long, List<OrderDetail>> details = orderDetailMapper.selectList(
                        new LambdaQueryWrapper<OrderDetail>().in(OrderDetail::getOrderId, orderIds))
                .stream().collect(Collectors.groupingBy(OrderDetail::getOrderId));
        List<Long> shopIds = list.stream().map(OrderReview::getShopId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> shopNames = shopIds.isEmpty() ? Collections.emptyMap()
                : shopMapper.selectBatchIds(shopIds).stream().collect(Collectors.toMap(Shop::getId, Shop::getName));
        for (OrderReview r : list) {
            AppUser u = users.get(r.getUserId());
            if (u != null) {
                r.setUserNickname(maskUser ? mask(u.getNickname()) : StrUtil.blankToDefault(u.getNickname(), "匿名用户"));
                r.setUserAvatar(u.getAvatar());
                if (!maskUser) r.setUserPhone(u.getPhone());
            } else {
                r.setUserNickname("匿名用户");
            }
            Orders o = orders.get(r.getOrderId());
            if (o != null) {
                r.setOrderNo(o.getOrderNo());
                r.setOrderType(o.getOrderType());
                r.setOrderTypeLabel(OrderType.labelOf(o.getOrderType()));
            }
            r.setItems(details.getOrDefault(r.getOrderId(), Collections.emptyList()).stream()
                    .map(d -> d.getName() + (d.getNumber() != null && d.getNumber() > 1 ? "x" + d.getNumber() : ""))
                    .collect(Collectors.joining("、")));
            r.setShopName(shopNames.get(r.getShopId()));
            if (r.getImages() == null) r.setImages(Collections.emptyList());
        }
    }

    /** 昵称脱敏："演示顾客A" → "演*A"；单字 → "x*" */
    static String mask(String name) {
        if (StrUtil.isBlank(name)) return "匿名用户";
        String n = name.trim();
        if (n.length() == 1) return n + "*";
        if (n.length() == 2) return n.charAt(0) + "*";
        return n.charAt(0) + "*" + n.charAt(n.length() - 1);
    }
}
