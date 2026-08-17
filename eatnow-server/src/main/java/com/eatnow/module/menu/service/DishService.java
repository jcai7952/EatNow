package com.eatnow.module.menu.service;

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
import com.eatnow.module.menu.entity.Category;
import com.eatnow.module.menu.entity.Dish;
import com.eatnow.module.menu.entity.SetmealDish;
import com.eatnow.module.menu.mapper.CategoryMapper;
import com.eatnow.module.menu.mapper.DishMapper;
import com.eatnow.module.menu.mapper.SetmealDishMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 菜品（按 ShopContext 当前门店） */
@Service
@RequiredArgsConstructor
public class DishService extends ServiceImpl<DishMapper, Dish> {

    private final CategoryMapper categoryMapper;
    private final SetmealDishMapper setmealDishMapper;

    public PageResult<Dish> page(PageQuery query, String name, Long categoryId, Integer status) {
        LambdaQueryWrapper<Dish> wrapper = new LambdaQueryWrapper<Dish>()
                .eq(Dish::getShopId, ShopContext.get())
                .like(StrUtil.isNotBlank(name), Dish::getName, name)
                .eq(categoryId != null, Dish::getCategoryId, categoryId)
                .eq(status != null, Dish::getStatus, status)
                .orderByAsc(Dish::getCategoryId).orderByAsc(Dish::getSort).orderByDesc(Dish::getCreateTime);
        Page<Dish> page = page(query.toPage(), wrapper);
        fillCategoryName(page.getRecords());
        return PageResult.of(page);
    }

    public List<Dish> listByCategory(Long categoryId, Integer status) {
        List<Dish> list = lambdaQuery()
                .eq(Dish::getShopId, ShopContext.get())
                .eq(categoryId != null, Dish::getCategoryId, categoryId)
                .eq(status != null, Dish::getStatus, status)
                .orderByAsc(Dish::getCategoryId).orderByAsc(Dish::getSort)
                .list();
        fillCategoryName(list);
        return list;
    }

    public Dish requireById(Long id) {
        Dish dish = id == null ? null : getById(id);
        if (dish == null) {
            throw new BusinessException("菜品不存在");
        }
        return dish;
    }

    /** 取菜品并校验属于当前门店（SUPER 不受限） */
    public Dish requireInShop(Long id) {
        Dish dish = requireById(id);
        if (!LoginHelper.isSuper() && !Objects.equals(dish.getShopId(), ShopContext.get())) {
            throw new BusinessException("菜品不存在");
        }
        return dish;
    }

    public Dish detail(Long id) {
        Dish dish = requireInShop(id);
        fillCategoryName(List.of(dish));
        return dish;
    }

    public Dish create(Dish dto) {
        Long shopId = ShopContext.get();
        checkName(shopId, dto.getName(), null);
        checkCategory(shopId, dto.getCategoryId());
        Dish dish = new Dish();
        dish.setShopId(shopId);
        copy(dto, dish);
        dish.setSales(0);
        if (dish.getStatus() == null) dish.setStatus(1);
        save(dish);
        return dish;
    }

    @Transactional
    public void update(Long id, Dish dto) {
        Dish dish = requireInShop(id);
        checkName(dish.getShopId(), dto.getName(), id);
        checkCategory(dish.getShopId(), dto.getCategoryId());
        copy(dto, dish);
        updateById(dish);
        // 同步套餐里的名称/价格快照
        setmealDishMapper.update(null, new LambdaUpdateWrapper<SetmealDish>()
                .eq(SetmealDish::getDishId, id)
                .set(SetmealDish::getName, dish.getName())
                .set(SetmealDish::getPrice, dish.getPrice()));
    }

    public void updateStatus(Long id, Integer status) {
        Dish dish = requireInShop(id);
        dish.setStatus(status);
        updateById(dish);
    }

    public void delete(Long id) {
        Dish dish = requireInShop(id);
        if (Integer.valueOf(1).equals(dish.getStatus())) {
            throw new BusinessException("起售中的菜品不能删除，请先停售");
        }
        Long inSetmeal = setmealDishMapper.selectCount(new LambdaQueryWrapper<SetmealDish>().eq(SetmealDish::getDishId, id));
        if (inSetmeal != null && inSetmeal > 0) {
            throw new BusinessException("该菜品已被套餐引用，无法删除");
        }
        removeById(id);
    }

    /** 提交订单时预扣库存：影响 0 行表示库存不足（stock 为 NULL 表示不限库存，直接返回 true） */
    public boolean deductStock(Long dishId, int number) {
        Dish dish = getById(dishId);
        if (dish == null) return false;
        if (dish.getStock() == null) return true;
        return lambdaUpdate().eq(Dish::getId, dishId).ge(Dish::getStock, number)
                .setSql("stock = stock - " + number).update();
    }

    /** 取消订单回补库存（仅限库存菜品） */
    public void restoreStock(Long dishId, int number) {
        lambdaUpdate().eq(Dish::getId, dishId).isNotNull(Dish::getStock)
                .setSql("stock = stock + " + number).update();
    }

    public void increaseSales(Long dishId, int number) {
        lambdaUpdate().eq(Dish::getId, dishId).setSql("sales = sales + " + number).update();
    }

    public void fillCategoryName(List<Dish> list) {
        if (list == null || list.isEmpty()) return;
        List<Long> ids = list.stream().map(Dish::getCategoryId).distinct().collect(Collectors.toList());
        Map<Long, String> names = categoryMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName, (a, b) -> a));
        list.forEach(d -> {
            d.setCategoryName(names.get(d.getCategoryId()));
            if (d.getFlavors() == null) d.setFlavors(Collections.emptyList());
        });
    }

    public Map<Long, Dish> mapByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return Collections.emptyMap();
        return listByIds(ids).stream().collect(Collectors.toMap(Dish::getId, Function.identity()));
    }

    private void copy(Dish from, Dish to) {
        to.setCategoryId(from.getCategoryId());
        to.setName(from.getName().trim());
        to.setPrice(from.getPrice());
        to.setImage(from.getImage());
        to.setDescription(from.getDescription());
        if (from.getStatus() != null) to.setStatus(from.getStatus());
        to.setStock(from.getStock());
        to.setIsRecommend(from.getIsRecommend() == null ? 0 : from.getIsRecommend());
        to.setSort(from.getSort() == null ? 0 : from.getSort());
        to.setFlavors(from.getFlavors() == null ? Collections.emptyList()
                : from.getFlavors().stream().filter(f -> f.getName() != null && !f.getName().isBlank()).collect(Collectors.toList()));
    }

    private void checkName(Long shopId, String name, Long excludeId) {
        if (name == null || name.isBlank()) throw new BusinessException("菜品名称不能为空");
        Dish exists = lambdaQuery().eq(Dish::getShopId, shopId).eq(Dish::getName, name.trim()).one();
        if (exists != null && !exists.getId().equals(excludeId)) {
            throw new BusinessException("菜品名称已存在");
        }
    }

    private void checkCategory(Long shopId, Long categoryId) {
        Category c = categoryId == null ? null : categoryMapper.selectById(categoryId);
        if (c == null || !Objects.equals(c.getShopId(), shopId)) throw new BusinessException("分类不存在");
        if (!Integer.valueOf(1).equals(c.getType())) throw new BusinessException("请选择菜品分类（非套餐分类）");
    }
}
