package com.eatnow.module.coupon.service;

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
import com.eatnow.module.coupon.entity.Coupon;
import com.eatnow.module.coupon.entity.UserCoupon;
import com.eatnow.module.coupon.mapper.CouponMapper;
import com.eatnow.module.coupon.mapper.UserCouponMapper;
import com.eatnow.module.order.entity.Orders;
import com.eatnow.module.order.mapper.OrdersMapper;
import com.eatnow.module.shop.entity.Shop;
import com.eatnow.module.shop.mapper.ShopMapper;
import com.eatnow.module.user.entity.AppUser;
import com.eatnow.module.user.mapper.AppUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 优惠券：模板管理 + 领取 / 使用 / 释放 */
@Service
@RequiredArgsConstructor
public class CouponService extends ServiceImpl<CouponMapper, Coupon> {

    private final UserCouponMapper userCouponMapper;
    private final AppUserMapper appUserMapper;
    private final OrdersMapper ordersMapper;
    private final ShopMapper shopMapper;

    // ------------------------------------------------------------------ 顾客端

    /** 领券中心：上架 + (通用 或 当前门店) + 在有效期内 + 未领完，附 receivedCount / canReceive */
    public List<Coupon> center(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        Long shopId = ShopContext.get();
        List<Coupon> list = lambdaQuery().eq(Coupon::getStatus, 1)
                .and(w -> w.isNull(Coupon::getShopId).or().eq(Coupon::getShopId, shopId))
                .orderByDesc(Coupon::getCreateTime).list();
        list = list.stream().filter(c -> inValidPeriod(c, now)).filter(c -> !exhausted(c)).collect(Collectors.toList());
        fillUserReceived(userId, list);
        fillShopName(list);
        return list;
    }

    /** 领取 */
    @Transactional
    public UserCoupon receive(Long userId, Long couponId) {
        Coupon c = requireById(couponId);
        if (!Integer.valueOf(1).equals(c.getStatus())) throw new BusinessException("优惠券已下架");
        if (c.getShopId() != null && !c.getShopId().equals(ShopContext.get())) throw new BusinessException("该券仅限指定门店领取");
        LocalDateTime now = LocalDateTime.now();
        if (!inValidPeriod(c, now)) throw new BusinessException("优惠券不在领取时间内");
        long received = userCouponMapper.selectCount(new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getUserId, userId).eq(UserCoupon::getCouponId, couponId));
        int limit = c.getPerUserLimit() == null ? 1 : c.getPerUserLimit();
        if (received >= limit) throw new BusinessException("已达到每人限领数量");
        // 总量控制：条件更新
        boolean ok = lambdaUpdate().eq(Coupon::getId, couponId)
                .and(w -> w.eq(Coupon::getTotal, -1).or().apply("issued < total"))
                .setSql("issued = issued + 1").update();
        if (!ok) throw new BusinessException("优惠券已领完");

        UserCoupon uc = new UserCoupon();
        uc.setUserId(userId);
        uc.setCouponId(c.getId());
        uc.setCouponName(c.getName());
        uc.setThreshold(nvl(c.getThreshold()));
        uc.setAmount(c.getAmount());
        uc.setStatus(UserCoupon.STATUS_UNUSED);
        uc.setReceiveTime(now);
        if (Integer.valueOf(Coupon.VALID_TYPE_FIXED).equals(c.getValidType())) {
            uc.setExpireTime(c.getEndTime());
        } else {
            int days = c.getValidDays() == null || c.getValidDays() <= 0 ? 30 : c.getValidDays();
            uc.setExpireTime(now.plusDays(days));
        }
        userCouponMapper.insert(uc);
        return uc;
    }

    /** 我的券（自动把过期的置为 2）；status 为空返回全部 */
    public List<UserCoupon> mine(Long userId, Integer status) {
        expireOverdue(userId);
        List<UserCoupon> list = userCouponMapper.selectList(new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getUserId, userId)
                .eq(status != null, UserCoupon::getStatus, status)
                .orderByAsc(UserCoupon::getStatus).orderByDesc(UserCoupon::getReceiveTime));
        fillCouponInfo(list);
        return list;
    }

    /** 当前门店可用券：未使用、未过期、门槛 ≤ amount、券通用或属当前门店 */
    public List<UserCoupon> usable(Long userId, BigDecimal amount) {
        expireOverdue(userId);
        BigDecimal amt = nvl(amount);
        LocalDateTime now = LocalDateTime.now();
        List<UserCoupon> list = userCouponMapper.selectList(new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getUserId, userId)
                .eq(UserCoupon::getStatus, UserCoupon.STATUS_UNUSED)
                .and(w -> w.isNull(UserCoupon::getExpireTime).or().gt(UserCoupon::getExpireTime, now))
                .le(UserCoupon::getThreshold, amt)
                .orderByDesc(UserCoupon::getAmount).orderByAsc(UserCoupon::getExpireTime));
        fillCouponInfo(list);
        Long shopId = ShopContext.get();
        return list.stream().filter(uc -> uc.getShopId() == null || uc.getShopId().equals(shopId)).collect(Collectors.toList());
    }

    /** 校验并锁定用户券（status 0→1，写 order_id），返回抵扣金额（不超过商品金额） */
    @Transactional
    public BigDecimal lock(Long userId, Long userCouponId, BigDecimal amount, Long orderId) {
        UserCoupon uc = userCouponMapper.selectById(userCouponId);
        if (uc == null || !uc.getUserId().equals(userId)) throw new BusinessException("优惠券不存在");
        if (uc.getStatus() == null || uc.getStatus() != UserCoupon.STATUS_UNUSED) throw new BusinessException("优惠券已使用或已过期");
        if (uc.getExpireTime() != null && uc.getExpireTime().isBefore(LocalDateTime.now())) throw new BusinessException("优惠券已过期");
        if (nvl(uc.getThreshold()).compareTo(nvl(amount)) > 0) {
            throw new BusinessException("未满足优惠券使用门槛（满 " + nvl(uc.getThreshold()).stripTrailingZeros().toPlainString() + " 元可用）");
        }
        Coupon c = getById(uc.getCouponId());
        if (c != null && c.getShopId() != null && !c.getShopId().equals(ShopContext.get())) {
            throw new BusinessException("该优惠券不适用于当前门店");
        }
        int rows = userCouponMapper.update(null, new LambdaUpdateWrapper<UserCoupon>()
                .eq(UserCoupon::getId, userCouponId).eq(UserCoupon::getStatus, UserCoupon.STATUS_UNUSED)
                .set(UserCoupon::getStatus, UserCoupon.STATUS_USED)
                .set(UserCoupon::getOrderId, orderId)
                .set(UserCoupon::getUseTime, LocalDateTime.now()));
        if (rows != 1) throw new BusinessException("优惠券状态已变更，请重新选择");
        BigDecimal deduct = nvl(uc.getAmount());
        return deduct.min(nvl(amount)).max(BigDecimal.ZERO);
    }

    /** 订单取消：释放券（status 1→0，清 order_id） */
    public void release(Long orderId) {
        if (orderId == null) return;
        userCouponMapper.update(null, new LambdaUpdateWrapper<UserCoupon>()
                .eq(UserCoupon::getOrderId, orderId).eq(UserCoupon::getStatus, UserCoupon.STATUS_USED)
                .set(UserCoupon::getStatus, UserCoupon.STATUS_UNUSED)
                .set(UserCoupon::getOrderId, null)
                .set(UserCoupon::getUseTime, null));
    }

    // ------------------------------------------------------------------ 管理端

    /** 分页：SUPER 全部；ADMIN 本店 + 通用 */
    public PageResult<Coupon> page(PageQuery query, String name, Integer status) {
        LambdaQueryWrapper<Coupon> wrapper = new LambdaQueryWrapper<Coupon>()
                .like(StrUtil.isNotBlank(name), Coupon::getName, name)
                .eq(status != null, Coupon::getStatus, status)
                .orderByDesc(Coupon::getCreateTime);
        if (!LoginHelper.isSuper()) {
            Long shopId = ShopContext.get();
            wrapper.and(w -> w.isNull(Coupon::getShopId).or().eq(Coupon::getShopId, shopId));
        }
        Page<Coupon> page = page(query.toPage(), wrapper);
        fillShopName(page.getRecords());
        return PageResult.of(page);
    }

    public Coupon create(Coupon dto) {
        validate(dto);
        Coupon c = new Coupon();
        copy(dto, c);
        c.setIssued(0);
        c.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        save(c);
        return c;
    }

    public void update(Long id, Coupon dto) {
        Coupon c = requireInScope(id);
        validate(dto);
        copy(dto, c);
        if (dto.getStatus() != null) c.setStatus(dto.getStatus());
        updateById(c);
        // shopId 置空（改为通用）需显式更新
        if (c.getShopId() == null) {
            lambdaUpdate().eq(Coupon::getId, id).set(Coupon::getShopId, null).update();
        }
    }

    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) throw new BusinessException("状态参数错误");
        Coupon c = requireInScope(id);
        c.setStatus(status);
        updateById(c);
    }

    /** 删除：有领取记录则改为停用 */
    public void delete(Long id) {
        Coupon c = requireInScope(id);
        long received = userCouponMapper.selectCount(new LambdaQueryWrapper<UserCoupon>().eq(UserCoupon::getCouponId, id));
        if (received > 0) {
            c.setStatus(0);
            updateById(c);
            throw new BusinessException("该券已有领取记录，已改为停用");
        }
        removeById(id);
    }

    /** 领取 / 使用记录（含用户手机、订单号） */
    public PageResult<UserCoupon> records(Long couponId, PageQuery query) {
        requireInScope(couponId);
        Page<UserCoupon> page = userCouponMapper.selectPage(query.toPage(), new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getCouponId, couponId).orderByDesc(UserCoupon::getReceiveTime));
        List<UserCoupon> list = page.getRecords();
        if (!list.isEmpty()) {
            List<Long> userIds = list.stream().map(UserCoupon::getUserId).distinct().toList();
            Map<Long, AppUser> users = appUserMapper.selectBatchIds(userIds).stream()
                    .collect(Collectors.toMap(AppUser::getId, Function.identity()));
            List<Long> orderIds = list.stream().map(UserCoupon::getOrderId).filter(Objects::nonNull).distinct().toList();
            Map<Long, String> orderNos = orderIds.isEmpty() ? Collections.emptyMap()
                    : ordersMapper.selectBatchIds(orderIds).stream().collect(Collectors.toMap(Orders::getId, Orders::getOrderNo));
            for (UserCoupon uc : list) {
                AppUser u = users.get(uc.getUserId());
                if (u != null) {
                    uc.setUserPhone(u.getPhone());
                    uc.setUserNickname(u.getNickname());
                }
                if (uc.getOrderId() != null) uc.setOrderNo(orderNos.get(uc.getOrderId()));
            }
        }
        return PageResult.of(page);
    }

    public Coupon requireById(Long id) {
        Coupon c = id == null ? null : getById(id);
        if (c == null) throw new BusinessException("优惠券不存在");
        return c;
    }

    // ------------------------------------------------------------------ 内部

    /** 非 SUPER 只能操作本店券（通用券仅 SUPER 可管理） */
    private Coupon requireInScope(Long id) {
        Coupon c = requireById(id);
        if (!LoginHelper.isSuper() && !Objects.equals(c.getShopId(), ShopContext.get())) {
            throw new BusinessException("无权操作该优惠券");
        }
        return c;
    }

    private void copy(Coupon from, Coupon to) {
        // ADMIN 只能创建本店券；SUPER 可指定门店或通用（null）
        if (LoginHelper.isSuper()) {
            if (from.getShopId() != null && shopMapper.selectById(from.getShopId()) == null) {
                throw new BusinessException("门店不存在");
            }
            to.setShopId(from.getShopId());
        } else {
            to.setShopId(ShopContext.get());
        }
        to.setName(from.getName().trim());
        to.setThreshold(nvl(from.getThreshold()));
        to.setAmount(from.getAmount());
        to.setTotal(from.getTotal() == null ? -1 : from.getTotal());
        to.setPerUserLimit(from.getPerUserLimit() == null || from.getPerUserLimit() < 1 ? 1 : from.getPerUserLimit());
        int validType = from.getValidType() == null ? Coupon.VALID_TYPE_DAYS : from.getValidType();
        to.setValidType(validType);
        if (validType == Coupon.VALID_TYPE_FIXED) {
            to.setStartTime(from.getStartTime());
            to.setEndTime(from.getEndTime());
            to.setValidDays(null);
        } else {
            to.setStartTime(null);
            to.setEndTime(null);
            to.setValidDays(from.getValidDays() == null || from.getValidDays() <= 0 ? 30 : from.getValidDays());
        }
        to.setDescription(from.getDescription());
    }

    private static void validate(Coupon dto) {
        if (dto.getAmount() == null || dto.getAmount().signum() <= 0) throw new BusinessException("减免金额必须大于 0");
        if (dto.getThreshold() != null && dto.getThreshold().signum() > 0 && dto.getAmount().compareTo(dto.getThreshold()) > 0) {
            throw new BusinessException("减免金额不能大于使用门槛");
        }
        int validType = dto.getValidType() == null ? Coupon.VALID_TYPE_DAYS : dto.getValidType();
        if (validType == Coupon.VALID_TYPE_FIXED) {
            if (dto.getStartTime() == null || dto.getEndTime() == null) throw new BusinessException("固定日期券需填写开始/结束时间");
            if (!dto.getEndTime().isAfter(dto.getStartTime())) throw new BusinessException("结束时间必须晚于开始时间");
        } else if (validType != Coupon.VALID_TYPE_DAYS) {
            throw new BusinessException("有效期类型不正确");
        }
        if (dto.getTotal() != null && dto.getTotal() < -1) throw new BusinessException("发放总量不合法");
    }

    private static boolean inValidPeriod(Coupon c, LocalDateTime now) {
        if (!Integer.valueOf(Coupon.VALID_TYPE_FIXED).equals(c.getValidType())) return true;
        if (c.getStartTime() != null && now.isBefore(c.getStartTime())) return false;
        return c.getEndTime() == null || !now.isAfter(c.getEndTime());
    }

    private static boolean exhausted(Coupon c) {
        int total = c.getTotal() == null ? -1 : c.getTotal();
        int issued = c.getIssued() == null ? 0 : c.getIssued();
        return total >= 0 && issued >= total;
    }

    private void fillUserReceived(Long userId, List<Coupon> list) {
        if (list.isEmpty()) return;
        List<Long> ids = list.stream().map(Coupon::getId).toList();
        Map<Long, Long> counts = userCouponMapper.selectList(new LambdaQueryWrapper<UserCoupon>()
                        .eq(UserCoupon::getUserId, userId).in(UserCoupon::getCouponId, ids))
                .stream().collect(Collectors.groupingBy(UserCoupon::getCouponId, Collectors.counting()));
        for (Coupon c : list) {
            int received = counts.getOrDefault(c.getId(), 0L).intValue();
            int limit = c.getPerUserLimit() == null ? 1 : c.getPerUserLimit();
            c.setReceivedCount(received);
            c.setCanReceive(received < limit && !exhausted(c));
        }
    }

    public void fillShopName(List<Coupon> list) {
        if (list == null || list.isEmpty()) return;
        List<Long> shopIds = list.stream().map(Coupon::getShopId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> names = shopIds.isEmpty() ? Collections.emptyMap()
                : shopMapper.selectBatchIds(shopIds).stream().collect(Collectors.toMap(Shop::getId, Shop::getName));
        list.forEach(c -> c.setShopName(c.getShopId() == null ? "全部门店" : names.get(c.getShopId())));
    }

    /** 补充模板信息（门店归属、说明） */
    private void fillCouponInfo(List<UserCoupon> list) {
        if (list.isEmpty()) return;
        List<Long> ids = list.stream().map(UserCoupon::getCouponId).distinct().toList();
        Map<Long, Coupon> coupons = listByIds(ids).stream().collect(Collectors.toMap(Coupon::getId, Function.identity()));
        for (UserCoupon uc : list) {
            Coupon c = coupons.get(uc.getCouponId());
            if (c != null) {
                uc.setShopId(c.getShopId());
                uc.setDescription(c.getDescription());
            }
        }
    }

    private void expireOverdue(Long userId) {
        userCouponMapper.update(null, new LambdaUpdateWrapper<UserCoupon>()
                .eq(UserCoupon::getUserId, userId).eq(UserCoupon::getStatus, UserCoupon.STATUS_UNUSED)
                .isNotNull(UserCoupon::getExpireTime).lt(UserCoupon::getExpireTime, LocalDateTime.now())
                .set(UserCoupon::getStatus, UserCoupon.STATUS_EXPIRED));
    }

    private static BigDecimal nvl(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
