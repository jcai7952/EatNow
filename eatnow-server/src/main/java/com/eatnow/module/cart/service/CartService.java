package com.eatnow.module.cart.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.eatnow.common.BusinessException;
import com.eatnow.common.ShopContext;
import com.eatnow.module.cart.dto.CartItemDTO;
import com.eatnow.module.cart.entity.CartItem;
import com.eatnow.module.cart.mapper.CartItemMapper;
import com.eatnow.module.menu.entity.Dish;
import com.eatnow.module.menu.entity.Setmeal;
import com.eatnow.module.menu.service.DishService;
import com.eatnow.module.menu.service.SetmealService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/** 服务端购物车（当前门店）：同菜同口味合并，数量 ≤0 删除 */
@Service
@RequiredArgsConstructor
public class CartService extends ServiceImpl<CartItemMapper, CartItem> {

    private final DishService dishService;
    private final SetmealService setmealService;

    public List<CartItem> list(Long userId) {
        return lambdaQuery().eq(CartItem::getUserId, userId).eq(CartItem::getShopId, ShopContext.get())
                .orderByAsc(CartItem::getCreateTime).list();
    }

    /** 加入（number 可为负数，合并后 ≤0 删除） */
    @Transactional
    public List<CartItem> add(Long userId, CartItemDTO dto) {
        merge(userId, ShopContext.get(), dto);
        return list(userId);
    }

    /** 直接设置数量（≤0 删除） */
    @Transactional
    public List<CartItem> updateNumber(Long userId, Long id, Integer number) {
        CartItem item = requireOwned(userId, id);
        if (number == null || number <= 0) {
            removeById(item.getId());
        } else {
            item.setNumber(number);
            updateById(item);
        }
        return list(userId);
    }

    @Transactional
    public List<CartItem> delete(Long userId, Long id) {
        CartItem item = requireOwned(userId, id);
        removeById(item.getId());
        return list(userId);
    }

    /** 清空当前门店购物车 */
    public void clear(Long userId) {
        clearForShop(userId, ShopContext.get());
    }

    public void clearForShop(Long userId, Long shopId) {
        remove(new LambdaQueryWrapper<CartItem>().eq(CartItem::getUserId, userId).eq(CartItem::getShopId, shopId));
    }

    /** 登录时把本地购物车合并上传（忽略非正数与无效商品） */
    @Transactional
    public List<CartItem> sync(Long userId, List<CartItemDTO> items) {
        Long shopId = ShopContext.get();
        if (items != null) {
            for (CartItemDTO dto : items) {
                if (dto == null || dto.getNumber() == null || dto.getNumber() <= 0) continue;
                try {
                    merge(userId, shopId, dto);
                } catch (BusinessException e) {
                    // 已下架/不存在的商品静默跳过
                }
            }
        }
        return list(userId);
    }

    // ------------------------------------------------------------------ 内部

    private void merge(Long userId, Long shopId, CartItemDTO dto) {
        if (dto.getNumber() == null || dto.getNumber() == 0) {
            throw new BusinessException("数量不能为 0");
        }
        if (dto.getDishId() == null && dto.getSetmealId() == null) {
            throw new BusinessException("请选择菜品或套餐");
        }
        String flavor = StrUtil.blankToDefault(dto.getFlavor(), null);
        LambdaQueryWrapper<CartItem> w = new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId).eq(CartItem::getShopId, shopId);
        if (dto.getDishId() != null) {
            w.eq(CartItem::getDishId, dto.getDishId());
        } else {
            w.eq(CartItem::getSetmealId, dto.getSetmealId());
        }
        if (flavor == null) {
            w.isNull(CartItem::getFlavor);
        } else {
            w.eq(CartItem::getFlavor, flavor);
        }
        CartItem exists = getOne(w, false);
        if (exists != null) {
            int n = exists.getNumber() + dto.getNumber();
            if (n <= 0) {
                removeById(exists.getId());
            } else {
                exists.setNumber(n);
                updateById(exists);
            }
            return;
        }
        if (dto.getNumber() <= 0) {
            return; // 不存在且为减少：无事可做
        }
        CartItem item = new CartItem();
        item.setUserId(userId);
        item.setShopId(shopId);
        item.setFlavor(flavor);
        item.setNumber(dto.getNumber());
        if (dto.getDishId() != null) {
            Dish dish = dishService.getById(dto.getDishId());
            if (dish == null || !Objects.equals(dish.getShopId(), shopId)) throw new BusinessException("菜品不存在");
            if (!Integer.valueOf(1).equals(dish.getStatus())) throw new BusinessException(dish.getName() + " 已停售");
            item.setDishId(dish.getId());
            item.setName(dish.getName());
            item.setImage(dish.getImage());
            item.setPrice(dish.getPrice());
        } else {
            Setmeal setmeal = setmealService.getById(dto.getSetmealId());
            if (setmeal == null || !Objects.equals(setmeal.getShopId(), shopId)) throw new BusinessException("套餐不存在");
            if (!Integer.valueOf(1).equals(setmeal.getStatus())) throw new BusinessException(setmeal.getName() + " 已停售");
            item.setSetmealId(setmeal.getId());
            item.setName(setmeal.getName());
            item.setImage(setmeal.getImage());
            item.setPrice(setmeal.getPrice());
        }
        save(item);
    }

    private CartItem requireOwned(Long userId, Long id) {
        CartItem item = id == null ? null : getById(id);
        if (item == null || !item.getUserId().equals(userId)) {
            throw new BusinessException("购物车项不存在");
        }
        return item;
    }
}
