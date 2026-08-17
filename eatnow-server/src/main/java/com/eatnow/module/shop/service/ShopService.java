package com.eatnow.module.shop.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.eatnow.common.BusinessException;
import com.eatnow.common.GeoUtil;
import com.eatnow.common.LoginHelper;
import com.eatnow.common.ShopContext;
import com.eatnow.module.order.entity.Orders;
import com.eatnow.module.order.mapper.OrdersMapper;
import com.eatnow.module.setting.entity.SysSetting;
import com.eatnow.module.setting.service.SettingService;
import com.eatnow.module.shop.entity.Shop;
import com.eatnow.module.shop.mapper.ShopMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ShopService extends ServiceImpl<ShopMapper, Shop> {

    private final OrdersMapper ordersMapper;
    private final SettingService settingService;

    // ------------------------------------------------------------------ 查询

    /** 当前门店（ShopContext） */
    public Shop current() {
        return requireById(ShopContext.get());
    }

    public Shop requireById(Long id) {
        Shop shop = id == null ? null : getById(id);
        if (shop == null) {
            throw new BusinessException("门店不存在");
        }
        return shop;
    }

    /** 启用中的门店（顾客端） */
    public List<Shop> listEnabled() {
        return lambdaQuery().eq(Shop::getStatus, 1).orderByAsc(Shop::getSort).orderByAsc(Shop::getId).list();
    }

    /** 管理端门店列表：SUPER 全部；ADMIN/STAFF 仅本店 */
    public List<Shop> listForAdmin() {
        if (LoginHelper.isSuper()) {
            List<Shop> list = lambdaQuery().orderByAsc(Shop::getSort).orderByAsc(Shop::getId).list();
            fillRating(list);
            return list;
        }
        Long shopId = LoginHelper.adminShopId();
        Shop shop = shopId == null ? null : getById(shopId);
        if (shop == null) {
            return Collections.emptyList();
        }
        fillRating(List.of(shop));
        return List.of(shop);
    }

    /** 顾客端门店列表：按距离升序（无坐标排后） */
    public List<Shop> listForApp(BigDecimal lng, BigDecimal lat) {
        List<Shop> list = listEnabled();
        fillRating(list);
        for (Shop s : list) {
            s.setDistanceKm(GeoUtil.round1(GeoUtil.distanceKm(lat, lng, s.getLatitude(), s.getLongitude())));
        }
        list.sort(Comparator.comparing(Shop::getDistanceKm, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Shop::getSort, Comparator.nullsLast(Comparator.naturalOrder())));
        return list;
    }

    /** 从 order_review 填充评分与评价数 */
    public void fillRating(List<Shop> shops) {
        if (shops == null || shops.isEmpty()) return;
        List<Long> ids = shops.stream().map(Shop::getId).toList();
        Map<Long, Map<String, Object>> byShop = new HashMap<>();
        for (Map<String, Object> row : baseMapper.selectRatings(ids)) {
            byShop.put(((Number) row.get("shopId")).longValue(), row);
        }
        for (Shop s : shops) {
            Map<String, Object> row = byShop.get(s.getId());
            if (row == null) {
                s.setRating(0.0);
                s.setReviewCount(0);
            } else {
                Object rating = row.get("rating");
                s.setRating(rating == null ? 0.0 : ((Number) rating).doubleValue());
                Object count = row.get("reviewCount");
                s.setReviewCount(count == null ? 0 : ((Number) count).longValue());
            }
        }
    }

    /** 当前门店配置（含评分、二维码基址） */
    public Shop currentConfig() {
        Shop shop = current();
        fillRating(List.of(shop));
        shop.setQrBaseUrl(settingService.get(SysSetting.QR_BASE_URL));
        return shop;
    }

    // ------------------------------------------------------------------ 当前门店配置

    /** 修改当前门店配置（SUPER/ADMIN）；qrBaseUrl 属系统设置，仅 SUPER 传入时写入 */
    public Shop updateCurrentConfig(Shop dto) {
        Shop shop = current();
        copyConfig(dto, shop);
        updateById(shop);
        if (StrUtil.isNotBlank(dto.getQrBaseUrl()) && LoginHelper.isSuper()) {
            settingService.set(SysSetting.QR_BASE_URL, dto.getQrBaseUrl().trim());
        }
        return currentConfig();
    }

    public void updateOpenStatus(Integer openStatus) {
        if (openStatus == null || (openStatus != 0 && openStatus != 1)) {
            throw new BusinessException("营业状态参数错误");
        }
        Shop shop = current();
        shop.setOpenStatus(openStatus);
        updateById(shop);
    }

    public boolean isOpen() {
        return Integer.valueOf(1).equals(current().getOpenStatus());
    }

    // ------------------------------------------------------------------ 门店管理（SUPER）

    public Shop create(Shop dto) {
        checkName(dto.getName(), null);
        Shop shop = new Shop();
        copyConfig(dto, shop);
        shop.setOpenStatus(dto.getOpenStatus() == null ? 1 : dto.getOpenStatus());
        shop.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        shop.setSort(dto.getSort() == null ? 0 : dto.getSort());
        save(shop);
        return shop;
    }

    public void update(Long id, Shop dto) {
        Shop shop = requireById(id);
        checkName(dto.getName(), id);
        copyConfig(dto, shop);
        if (dto.getStatus() != null) shop.setStatus(dto.getStatus());
        updateById(shop);
    }

    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("门店状态参数错误");
        }
        Shop shop = requireById(id);
        if (status == 0 && shop.getId() == ShopContext.DEFAULT_SHOP_ID) {
            throw new BusinessException("总店不能停用");
        }
        shop.setStatus(status);
        updateById(shop);
    }

    public void delete(Long id) {
        Shop shop = requireById(id);
        if (shop.getId() == ShopContext.DEFAULT_SHOP_ID) {
            throw new BusinessException("总店不能删除");
        }
        Long orders = ordersMapper.selectCount(new LambdaQueryWrapper<Orders>().eq(Orders::getShopId, id));
        if (orders != null && orders > 0) {
            throw new BusinessException("该门店已有订单记录，无法删除，可改为停用");
        }
        removeById(id);
    }

    // ------------------------------------------------------------------ 内部

    private void copyConfig(Shop from, Shop to) {
        to.setName(from.getName() == null ? to.getName() : from.getName().trim());
        to.setLogo(from.getLogo());
        to.setPhone(from.getPhone());
        to.setAddress(from.getAddress());
        to.setLongitude(from.getLongitude());
        to.setLatitude(from.getLatitude());
        to.setAnnouncement(from.getAnnouncement());
        to.setBusinessHours(from.getBusinessHours());
        if (from.getOpenStatus() != null) to.setOpenStatus(from.getOpenStatus());
        to.setDeliveryFee(nvl(from.getDeliveryFee()));
        to.setMinDeliveryAmount(nvl(from.getMinDeliveryAmount()));
        to.setPackingFee(nvl(from.getPackingFee()));
        to.setDeliveryRangeKm(from.getDeliveryRangeKm() == null
                ? (to.getDeliveryRangeKm() == null ? BigDecimal.valueOf(5) : to.getDeliveryRangeKm())
                : from.getDeliveryRangeKm());
        to.setPrinterSn(StrUtil.blankToDefault(from.getPrinterSn(), null));
        if (from.getSort() != null) to.setSort(from.getSort());
    }

    private void checkName(String name, Long excludeId) {
        if (StrUtil.isBlank(name)) {
            throw new BusinessException("门店名称不能为空");
        }
        Shop exists = lambdaQuery().eq(Shop::getName, name.trim()).one();
        if (exists != null && !exists.getId().equals(excludeId)) {
            throw new BusinessException("门店名称已存在");
        }
    }

    private static BigDecimal nvl(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
