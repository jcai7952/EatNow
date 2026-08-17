package com.eatnow.module.coupon.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.eatnow.common.BusinessException;
import com.eatnow.common.PageQuery;
import com.eatnow.common.PageResult;
import com.eatnow.module.coupon.entity.PointsLog;
import com.eatnow.module.coupon.mapper.PointsLogMapper;
import com.eatnow.module.setting.entity.SysSetting;
import com.eatnow.module.setting.service.SettingService;
import com.eatnow.module.user.entity.AppUser;
import com.eatnow.module.user.mapper.AppUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 会员积分：所有变动通过条件 UPDATE（points = points + delta WHERE points + delta >= 0）原子完成，并写 points_log。
 * 规则来自 sys_setting：points_earn_rate / points_deduct_per_yuan / points_max_deduct_ratio / review_reward_points。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PointsService extends ServiceImpl<PointsLogMapper, PointsLog> {

    private final AppUserMapper appUserMapper;
    private final SettingService settingService;

    // ------------------------------------------------------------------ 规则

    public BigDecimal earnRate() {
        return settingService.getDecimal(SysSetting.POINTS_EARN_RATE, BigDecimal.ONE);
    }

    public int deductPerYuan() {
        int v = settingService.getInt(SysSetting.POINTS_DEDUCT_PER_YUAN, 100);
        return v <= 0 ? 100 : v;
    }

    public BigDecimal maxDeductRatio() {
        return settingService.getDecimal(SysSetting.POINTS_MAX_DEDUCT_RATIO, new BigDecimal("0.5"));
    }

    public int reviewRewardPoints() {
        return Math.max(0, settingService.getInt(SysSetting.REVIEW_REWARD_POINTS, 5));
    }

    /** → {earnRate, deductPerYuan, maxDeductRatio, reviewRewardPoints} */
    public Map<String, Object> rule() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("earnRate", earnRate());
        m.put("deductPerYuan", deductPerYuan());
        m.put("maxDeductRatio", maxDeductRatio());
        m.put("reviewRewardPoints", reviewRewardPoints());
        return m;
    }

    /** 当前余额 */
    public int balance(Long userId) {
        AppUser user = appUserMapper.selectById(userId);
        return user == null || user.getPoints() == null ? 0 : user.getPoints();
    }

    /** 本单最多可用积分：min(余额, floor(商品金额 × 最大抵扣比例 × 每元积分)) */
    public int maxUsable(Long userId, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) return 0;
        int byRatio = amount.multiply(maxDeductRatio()).multiply(BigDecimal.valueOf(deductPerYuan()))
                .setScale(0, RoundingMode.FLOOR).intValue();
        return Math.max(0, Math.min(balance(userId), byRatio));
    }

    /** 积分对应抵扣金额（2 位小数，向下取整） */
    public BigDecimal toAmount(int points) {
        if (points <= 0) return BigDecimal.ZERO;
        return BigDecimal.valueOf(points).divide(BigDecimal.valueOf(deductPerYuan()), 2, RoundingMode.FLOOR);
    }

    /** 支付成功可得积分：floor(实付 × earnRate) */
    public int earnFor(BigDecimal totalAmount) {
        if (totalAmount == null || totalAmount.signum() <= 0) return 0;
        return totalAmount.multiply(earnRate()).setScale(0, RoundingMode.FLOOR).intValue();
    }

    // ------------------------------------------------------------------ 变动

    /** 下单抵扣（type 2） */
    @Transactional
    public void deduct(Long userId, int points, Long orderId) {
        if (points <= 0) return;
        change(userId, -points, PointsLog.TYPE_DEDUCT, orderId, "下单抵扣", "积分不足");
    }

    /** 支付成功获得（type 1） */
    @Transactional
    public int earn(Long userId, BigDecimal totalAmount, Long orderId) {
        int points = earnFor(totalAmount);
        if (points <= 0) return 0;
        if (exists(orderId, PointsLog.TYPE_EARN)) return 0; // 幂等
        change(userId, points, PointsLog.TYPE_EARN, orderId, "消费获得", null);
        return points;
    }

    /** 取消订单退回抵扣的积分（type 4） */
    @Transactional
    public void refundOnCancel(Long userId, Long orderId) {
        if (orderId == null || exists(orderId, PointsLog.TYPE_REFUND)) return;
        PointsLog deducted = getOne(new LambdaQueryWrapper<PointsLog>()
                .eq(PointsLog::getOrderId, orderId).eq(PointsLog::getType, PointsLog.TYPE_DEDUCT), false);
        if (deducted == null || deducted.getChangePoints() == null || deducted.getChangePoints() >= 0) return;
        change(userId, -deducted.getChangePoints(), PointsLog.TYPE_REFUND, orderId, "取消订单退回", null);
    }

    /** 已付订单退款：扣回支付时获得的积分（type 3；余额不足时扣至 0） */
    @Transactional
    public void revokeOnRefund(Long userId, Long orderId) {
        if (orderId == null || exists(orderId, PointsLog.TYPE_REVOKE)) return;
        PointsLog earned = getOne(new LambdaQueryWrapper<PointsLog>()
                .eq(PointsLog::getOrderId, orderId).eq(PointsLog::getType, PointsLog.TYPE_EARN), false);
        if (earned == null || earned.getChangePoints() == null || earned.getChangePoints() <= 0) return;
        int revoke = Math.min(earned.getChangePoints(), balance(userId));
        if (revoke <= 0) return;
        change(userId, -revoke, PointsLog.TYPE_REVOKE, orderId, "退款扣回", null);
    }

    /** 评价奖励（type 5） */
    @Transactional
    public int reward(Long userId, Long orderId) {
        int points = reviewRewardPoints();
        if (points <= 0 || exists(orderId, PointsLog.TYPE_REVIEW)) return 0;
        change(userId, points, PointsLog.TYPE_REVIEW, orderId, "评价奖励", null);
        return points;
    }

    /** 积分流水分页 */
    public PageResult<PointsLog> log(Long userId, PageQuery query) {
        Page<PointsLog> page = page(query.toPage(), new LambdaQueryWrapper<PointsLog>()
                .eq(PointsLog::getUserId, userId).orderByDesc(PointsLog::getCreateTime).orderByDesc(PointsLog::getId));
        page.getRecords().forEach(l -> l.setTypeLabel(PointsLog.labelOf(l.getType())));
        return PageResult.of(page);
    }

    // ------------------------------------------------------------------ 内部

    private boolean exists(Long orderId, int type) {
        if (orderId == null) return false;
        return count(new LambdaQueryWrapper<PointsLog>().eq(PointsLog::getOrderId, orderId).eq(PointsLog::getType, type)) > 0;
    }

    private void change(Long userId, int delta, int type, Long orderId, String remark, String insufficientMsg) {
        int rows = appUserMapper.changePoints(userId, delta);
        if (rows != 1) {
            throw new BusinessException(insufficientMsg == null ? "积分变动失败" : insufficientMsg);
        }
        PointsLog entry = new PointsLog();
        entry.setUserId(userId);
        entry.setChangePoints(delta);
        entry.setBalance(balance(userId));
        entry.setType(type);
        entry.setOrderId(orderId);
        entry.setRemark(remark);
        entry.setCreateTime(LocalDateTime.now());
        save(entry);
    }
}
