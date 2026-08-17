package com.eatnow.module.menu.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.eatnow.common.BusinessException;
import com.eatnow.common.LoginHelper;
import com.eatnow.common.PageQuery;
import com.eatnow.common.PageResult;
import com.eatnow.common.ShopContext;
import com.eatnow.module.menu.entity.Category;
import com.eatnow.module.menu.entity.Dish;
import com.eatnow.module.menu.entity.Setmeal;
import com.eatnow.module.menu.entity.SetmealDish;
import com.eatnow.module.menu.mapper.CategoryMapper;
import com.eatnow.module.menu.mapper.DishMapper;
import com.eatnow.module.menu.mapper.SetmealDishMapper;
import com.eatnow.module.menu.mapper.SetmealMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 套餐（按 ShopContext 当前门店） */
@Service
@RequiredArgsConstructor
public class SetmealService extends ServiceImpl<SetmealMapper, Setmeal> {

    private final SetmealDishMapper setmealDishMapper;
    private final DishMapper dishMapper;
    private final CategoryMapper categoryMapper;

    public PageResult<Setmeal> page(PageQuery query, String name, Long categoryId, Integer status) {
        LambdaQueryWrapper<Setmeal> wrapper = new LambdaQueryWrapper<Setmeal>()
                .eq(Setmeal::getShopId, ShopContext.get())
                .like(StrUtil.isNotBlank(name), Setmeal::getName, name)
                .eq(categoryId != null, Setmeal::getCategoryId, categoryId)
                .eq(status != null, Setmeal::getStatus, status)
                .orderByAsc(Setmeal::getSort).orderByDesc(Setmeal::getCreateTime);
        Page<Setmeal> page = page(query.toPage(), wrapper);
        fill(page.getRecords());
        return PageResult.of(page);
    }

    public List<Setmeal> listOnSale() {
        List<Setmeal> list = lambdaQuery().eq(Setmeal::getShopId, ShopContext.get())
                .eq(Setmeal::getStatus, 1).orderByAsc(Setmeal::getSort).list();
        fill(list);
        return list;
    }

    public Setmeal requireById(Long id) {
        Setmeal s = id == null ? null : getById(id);
        if (s == null) throw new BusinessException("套餐不存在");
        return s;
    }

    /** 取套餐并校验属于当前门店（SUPER 不受限） */
    public Setmeal requireInShop(Long id) {
        Setmeal s = requireById(id);
        if (!LoginHelper.isSuper() && !Objects.equals(s.getShopId(), ShopContext.get())) {
            throw new BusinessException("套餐不存在");
        }
        return s;
    }

    public Setmeal detail(Long id) {
        Setmeal s = requireInShop(id);
        fill(List.of(s));
        return s;
    }

    @Transactional
    public Setmeal create(Setmeal dto) {
        Long shopId = ShopContext.get();
        checkName(shopId, dto.getName(), null);
        checkCategory(shopId, dto.getCategoryId());
        Setmeal s = new Setmeal();
        s.setShopId(shopId);
        copy(dto, s);
        s.setSales(0);
        if (s.getStatus() == null) s.setStatus(1);
        save(s);
        saveDishes(shopId, s.getId(), dto.getDishes());
        Setmeal created = requireById(s.getId());
        fill(List.of(created));
        return created;
    }

    @Transactional
    public void update(Long id, Setmeal dto) {
        Setmeal s = requireInShop(id);
        checkName(s.getShopId(), dto.getName(), id);
        checkCategory(s.getShopId(), dto.getCategoryId());
        copy(dto, s);
        updateById(s);
        setmealDishMapper.delete(new LambdaQueryWrapper<SetmealDish>().eq(SetmealDish::getSetmealId, id));
        saveDishes(s.getShopId(), id, dto.getDishes());
    }

    public void updateStatus(Long id, Integer status) {
        Setmeal s = requireInShop(id);
        if (Integer.valueOf(1).equals(status)) {
            // 起售时校验包含的菜品均在售
            List<SetmealDish> dishes = listDishes(id);
            if (dishes.isEmpty()) throw new BusinessException("套餐未包含任何菜品，无法起售");
            List<Long> dishIds = dishes.stream().map(SetmealDish::getDishId).collect(Collectors.toList());
            long offSale = dishMapper.selectList(new LambdaQueryWrapper<Dish>().in(Dish::getId, dishIds))
                    .stream().filter(d -> !Integer.valueOf(1).equals(d.getStatus())).count();
            if (offSale > 0) throw new BusinessException("套餐内含停售菜品，无法起售");
        }
        s.setStatus(status);
        updateById(s);
    }

    @Transactional
    public void delete(Long id) {
        Setmeal s = requireInShop(id);
        if (Integer.valueOf(1).equals(s.getStatus())) {
            throw new BusinessException("起售中的套餐不能删除，请先停售");
        }
        setmealDishMapper.delete(new LambdaQueryWrapper<SetmealDish>().eq(SetmealDish::getSetmealId, id));
        removeById(id);
    }

    public void increaseSales(Long id, int number) {
        lambdaUpdate().eq(Setmeal::getId, id).setSql("sales = sales + " + number).update();
    }

    public List<SetmealDish> listDishes(Long setmealId) {
        return setmealDishMapper.selectList(new LambdaQueryWrapper<SetmealDish>().eq(SetmealDish::getSetmealId, setmealId));
    }

    public Map<Long, Setmeal> mapByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return Collections.emptyMap();
        return listByIds(ids).stream().collect(Collectors.toMap(Setmeal::getId, Function.identity()));
    }

    /** 填充 dishes 与 categoryName */
    public void fill(List<Setmeal> list) {
        if (list == null || list.isEmpty()) return;
        List<Long> ids = list.stream().map(Setmeal::getId).collect(Collectors.toList());
        Map<Long, List<SetmealDish>> dishMap = setmealDishMapper.selectList(
                        new LambdaQueryWrapper<SetmealDish>().in(SetmealDish::getSetmealId, ids))
                .stream().collect(Collectors.groupingBy(SetmealDish::getSetmealId));
        List<Long> categoryIds = list.stream().map(Setmeal::getCategoryId).distinct().collect(Collectors.toList());
        Map<Long, String> names = categoryMapper.selectBatchIds(categoryIds).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName, (a, b) -> a));
        list.forEach(s -> {
            s.setDishes(dishMap.getOrDefault(s.getId(), Collections.emptyList()));
            s.setCategoryName(names.get(s.getCategoryId()));
        });
    }

    private void saveDishes(Long shopId, Long setmealId, List<SetmealDish> dishes) {
        if (dishes == null || dishes.isEmpty()) {
            throw new BusinessException("请至少选择一个菜品");
        }
        List<Long> dishIds = dishes.stream().map(SetmealDish::getDishId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, Dish> dishMap = dishIds.isEmpty() ? Collections.emptyMap()
                : dishMapper.selectBatchIds(dishIds).stream().collect(Collectors.toMap(Dish::getId, Function.identity()));
        for (SetmealDish sd : dishes) {
            Dish dish = sd.getDishId() == null ? null : dishMap.get(sd.getDishId());
            if (dish == null || !Objects.equals(dish.getShopId(), shopId)) {
                throw new BusinessException("套餐包含的菜品不存在或不属于当前门店");
            }
            SetmealDish row = new SetmealDish();
            row.setSetmealId(setmealId);
            row.setDishId(dish.getId());
            row.setName(dish.getName());
            row.setPrice(dish.getPrice());
            row.setCopies(sd.getCopies() == null || sd.getCopies() < 1 ? 1 : sd.getCopies());
            setmealDishMapper.insert(row);
        }
    }

    private void copy(Setmeal from, Setmeal to) {
        to.setCategoryId(from.getCategoryId());
        to.setName(from.getName().trim());
        to.setPrice(from.getPrice());
        to.setImage(from.getImage());
        to.setDescription(from.getDescription());
        if (from.getStatus() != null) to.setStatus(from.getStatus());
        to.setSort(from.getSort() == null ? 0 : from.getSort());
    }

    private void checkName(Long shopId, String name, Long excludeId) {
        if (name == null || name.isBlank()) throw new BusinessException("套餐名称不能为空");
        Setmeal exists = lambdaQuery().eq(Setmeal::getShopId, shopId).eq(Setmeal::getName, name.trim()).one();
        if (exists != null && !exists.getId().equals(excludeId)) {
            throw new BusinessException("套餐名称已存在");
        }
    }

    private void checkCategory(Long shopId, Long categoryId) {
        Category c = categoryId == null ? null : categoryMapper.selectById(categoryId);
        if (c == null || !Objects.equals(c.getShopId(), shopId)) throw new BusinessException("分类不存在");
        if (!Integer.valueOf(2).equals(c.getType())) throw new BusinessException("请选择套餐分类");
    }
}
