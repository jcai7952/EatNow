package com.eatnow.module.rider.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.eatnow.common.BusinessException;
import com.eatnow.common.LoginHelper;
import com.eatnow.common.PageQuery;
import com.eatnow.common.PageResult;
import com.eatnow.common.ShopContext;
import com.eatnow.common.enums.DeliveryStatus;
import com.eatnow.module.order.entity.Orders;
import com.eatnow.module.order.mapper.OrdersMapper;
import com.eatnow.module.rider.entity.Rider;
import com.eatnow.module.rider.mapper.RiderMapper;
import com.eatnow.module.shop.entity.Shop;
import com.eatnow.module.shop.mapper.ShopMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RiderService extends ServiceImpl<RiderMapper, Rider> {

    private final OrdersMapper ordersMapper;
    private final ShopMapper shopMapper;

    public Rider requireById(Long id) {
        Rider rider = id == null ? null : getById(id);
        if (rider == null) {
            throw new BusinessException("骑手不存在");
        }
        return rider;
    }

    /** 当前门店内的骑手，用于管理端操作 */
    public Rider requireInShop(Long id) {
        Rider rider = requireById(id);
        if (!LoginHelper.isSuper() && !Objects.equals(rider.getShopId(), ShopContext.get())) {
            throw new BusinessException("骑手不存在");
        }
        return rider;
    }

    public Rider getByPhone(String phone) {
        return lambdaQuery().eq(Rider::getPhone, phone).one();
    }

    /** 分页（当前门店） */
    public PageResult<Rider> page(PageQuery query, String keyword) {
        LambdaQueryWrapper<Rider> wrapper = new LambdaQueryWrapper<Rider>()
                .eq(Rider::getShopId, ShopContext.get())
                .and(StrUtil.isNotBlank(keyword), w -> w.like(Rider::getName, keyword).or().like(Rider::getPhone, keyword))
                .orderByDesc(Rider::getOnline).orderByAsc(Rider::getCreateTime);
        Page<Rider> page = page(query.toPage(), wrapper);
        fillShopName(page.getRecords());
        return PageResult.of(page);
    }

    public Rider create(Rider dto) {
        checkPhone(dto.getPhone(), null);
        Rider rider = new Rider();
        rider.setShopId(ShopContext.get());
        rider.setName(dto.getName().trim());
        rider.setPhone(dto.getPhone().trim());
        rider.setAvatar(dto.getAvatar());
        rider.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        rider.setOnline(0);
        save(rider);
        return rider;
    }

    public void update(Long id, Rider dto) {
        Rider rider = requireInShop(id);
        checkPhone(dto.getPhone(), id);
        rider.setName(dto.getName().trim());
        rider.setPhone(dto.getPhone().trim());
        rider.setAvatar(dto.getAvatar());
        if (dto.getStatus() != null) rider.setStatus(dto.getStatus());
        updateById(rider);
    }

    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("状态参数错误");
        }
        Rider rider = requireInShop(id);
        rider.setStatus(status);
        if (status == 0) rider.setOnline(0);
        updateById(rider);
    }

    public void delete(Long id) {
        Rider rider = requireInShop(id);
        Long doing = ordersMapper.selectCount(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getRiderId, id)
                .in(Orders::getDeliveryStatus, List.of(DeliveryStatus.ASSIGNED, DeliveryStatus.DELIVERING)));
        if (doing != null && doing > 0) {
            throw new BusinessException("该骑手还有配送中的订单，无法删除");
        }
        removeById(rider.getId());
    }

    /** 骑手上下线 */
    public void updateOnline(Long riderId, Integer online) {
        if (online == null || (online != 0 && online != 1)) {
            throw new BusinessException("online 参数错误");
        }
        Rider rider = requireById(riderId);
        rider.setOnline(online);
        updateById(rider);
    }

    public Rider profile(Long riderId) {
        Rider rider = requireById(riderId);
        fillShopName(List.of(rider));
        return rider;
    }

    public void fillShopName(List<Rider> riders) {
        if (riders == null || riders.isEmpty()) return;
        List<Long> shopIds = riders.stream().map(Rider::getShopId).filter(Objects::nonNull).distinct().toList();
        if (shopIds.isEmpty()) return;
        Map<Long, String> names = shopMapper.selectBatchIds(shopIds).stream()
                .collect(Collectors.toMap(Shop::getId, Shop::getName, (a, b) -> a));
        riders.forEach(r -> r.setShopName(names.get(r.getShopId())));
    }

    private void checkPhone(String phone, Long excludeId) {
        if (StrUtil.isBlank(phone)) {
            throw new BusinessException("手机号不能为空");
        }
        Rider exists = getByPhone(phone.trim());
        if (exists != null && !exists.getId().equals(excludeId)) {
            throw new BusinessException("该手机号已被其他骑手使用");
        }
    }
}
