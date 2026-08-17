package com.eatnow.module.menu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.eatnow.common.BusinessException;
import com.eatnow.common.LoginHelper;
import com.eatnow.common.ShopContext;
import com.eatnow.module.menu.entity.Category;
import com.eatnow.module.menu.entity.Dish;
import com.eatnow.module.menu.entity.Setmeal;
import com.eatnow.module.menu.mapper.CategoryMapper;
import com.eatnow.module.menu.mapper.DishMapper;
import com.eatnow.module.menu.mapper.SetmealMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/** 分类（按 ShopContext 当前门店） */
@Service
@RequiredArgsConstructor
public class CategoryService extends ServiceImpl<CategoryMapper, Category> {

    private final DishMapper dishMapper;
    private final SetmealMapper setmealMapper;

    public List<Category> list(Integer type, Integer status) {
        return lambdaQuery()
                .eq(Category::getShopId, ShopContext.get())
                .eq(type != null, Category::getType, type)
                .eq(status != null, Category::getStatus, status)
                .orderByAsc(Category::getSort).orderByAsc(Category::getCreateTime)
                .list();
    }

    public Category requireById(Long id) {
        Category c = id == null ? null : getById(id);
        if (c == null) {
            throw new BusinessException("分类不存在");
        }
        return c;
    }

    /** 取分类并校验属于当前门店（SUPER 不受限） */
    public Category requireInShop(Long id) {
        Category c = requireById(id);
        if (!LoginHelper.isSuper() && !Objects.equals(c.getShopId(), ShopContext.get())) {
            throw new BusinessException("分类不存在");
        }
        return c;
    }

    public Category create(Category dto) {
        Long shopId = ShopContext.get();
        checkName(shopId, dto.getName(), null);
        Category c = new Category();
        c.setShopId(shopId);
        c.setName(dto.getName().trim());
        c.setType(dto.getType() == null ? 1 : dto.getType());
        c.setSort(dto.getSort() == null ? 0 : dto.getSort());
        c.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        save(c);
        return c;
    }

    public void update(Long id, Category dto) {
        Category c = requireInShop(id);
        checkName(c.getShopId(), dto.getName(), id);
        c.setName(dto.getName().trim());
        if (dto.getType() != null) c.setType(dto.getType());
        if (dto.getSort() != null) c.setSort(dto.getSort());
        if (dto.getStatus() != null) c.setStatus(dto.getStatus());
        updateById(c);
    }

    public void updateStatus(Long id, Integer status) {
        Category c = requireInShop(id);
        c.setStatus(status);
        updateById(c);
    }

    public void delete(Long id) {
        requireInShop(id);
        Long dishes = dishMapper.selectCount(new LambdaQueryWrapper<Dish>().eq(Dish::getCategoryId, id));
        Long setmeals = setmealMapper.selectCount(new LambdaQueryWrapper<Setmeal>().eq(Setmeal::getCategoryId, id));
        if ((dishes != null && dishes > 0) || (setmeals != null && setmeals > 0)) {
            throw new BusinessException("该分类下还有菜品或套餐，无法删除");
        }
        removeById(id);
    }

    private void checkName(Long shopId, String name, Long excludeId) {
        if (name == null || name.isBlank()) {
            throw new BusinessException("分类名称不能为空");
        }
        Category exists = lambdaQuery().eq(Category::getShopId, shopId).eq(Category::getName, name.trim()).one();
        if (exists != null && !exists.getId().equals(excludeId)) {
            throw new BusinessException("分类名称已存在");
        }
    }
}
