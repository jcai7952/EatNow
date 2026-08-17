package com.eatnow.module.employee.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.eatnow.common.BusinessException;
import com.eatnow.common.LoginHelper;
import com.eatnow.common.PageQuery;
import com.eatnow.common.PageResult;
import com.eatnow.common.Result;
import com.eatnow.common.ShopContext;
import com.eatnow.module.employee.dto.EmployeeDTO;
import com.eatnow.module.employee.entity.AdminUser;
import com.eatnow.module.employee.mapper.AdminUserMapper;
import com.eatnow.module.shop.entity.Shop;
import com.eatnow.module.shop.mapper.ShopMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 员工管理：SUPER 管全部（可按 shopId 过滤）；ADMIN 只管本店（新增/编辑强制 shop_id 为本店，且不能创建 SUPER）。
 */
@Service
@RequiredArgsConstructor
public class EmployeeService extends ServiceImpl<AdminUserMapper, AdminUser> {

    public static final String DEFAULT_PASSWORD = "123456";

    private final ShopMapper shopMapper;

    public AdminUser getByUsername(String username) {
        return lambdaQuery().eq(AdminUser::getUsername, username).one();
    }

    /** 分页：SUPER 可选 shopId 过滤（不传为全部）；ADMIN/STAFF 仅本店 */
    public PageResult<AdminUser> page(PageQuery query, String keyword, Long shopId) {
        Long scopeShopId = LoginHelper.isSuper() ? shopId : LoginHelper.adminShopId();
        boolean scoped = !LoginHelper.isSuper() || shopId != null;
        LambdaQueryWrapper<AdminUser> wrapper = new LambdaQueryWrapper<AdminUser>()
                .eq(scoped && scopeShopId != null, AdminUser::getShopId, scopeShopId)
                .and(StrUtil.isNotBlank(keyword), w -> w.like(AdminUser::getUsername, keyword)
                        .or().like(AdminUser::getName, keyword)
                        .or().like(AdminUser::getPhone, keyword))
                .orderByAsc(AdminUser::getCreateTime);
        Page<AdminUser> page = page(query.toPage(), wrapper);
        fillShopName(page.getRecords());
        return PageResult.of(page);
    }

    public AdminUser create(EmployeeDTO dto) {
        if (getByUsername(dto.getUsername()) != null) {
            throw new BusinessException("登录名已存在");
        }
        AdminUser user = new AdminUser();
        user.setUsername(dto.getUsername());
        String pwd = StrUtil.blankToDefault(dto.getPassword(), DEFAULT_PASSWORD);
        user.setPassword(BCrypt.hashpw(pwd));
        user.setName(dto.getName());
        user.setPhone(dto.getPhone());
        user.setAvatar(dto.getAvatar());
        applyRoleAndShop(user, dto);
        user.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        save(user);
        fillShopName(List.of(user));
        return user;
    }

    public void update(Long id, EmployeeDTO dto) {
        AdminUser user = requireInScope(id);
        AdminUser exists = getByUsername(dto.getUsername());
        if (exists != null && !exists.getId().equals(id)) {
            throw new BusinessException("登录名已存在");
        }
        user.setUsername(dto.getUsername());
        user.setName(dto.getName());
        user.setPhone(dto.getPhone());
        user.setAvatar(dto.getAvatar());
        applyRoleAndShop(user, dto);
        if (dto.getStatus() != null) {
            user.setStatus(dto.getStatus());
        }
        if (StrUtil.isNotBlank(dto.getPassword())) {
            user.setPassword(BCrypt.hashpw(dto.getPassword()));
        }
        // shopId 为 null 时 MP 默认不更新该列，SUPER 角色需显式置空
        if (user.getShopId() == null) {
            lambdaUpdate().eq(AdminUser::getId, id).set(AdminUser::getShopId, null).update();
        }
        updateById(user);
    }

    public void updateStatus(Long id, Integer status) {
        AdminUser user = requireInScope(id);
        if (user.getId().equals(LoginHelper.adminId()) && status == 0) {
            throw new BusinessException("不能禁用当前登录账号");
        }
        user.setStatus(status);
        updateById(user);
    }

    public void resetPassword(Long id) {
        AdminUser user = requireInScope(id);
        user.setPassword(BCrypt.hashpw(DEFAULT_PASSWORD));
        updateById(user);
    }

    public void delete(Long id) {
        AdminUser user = requireInScope(id);
        if (user.getId().equals(LoginHelper.adminId())) {
            throw new BusinessException("不能删除当前登录账号");
        }
        removeById(id);
    }

    public void changePassword(Long id, String oldPassword, String newPassword) {
        AdminUser user = requireById(id);
        if (!BCrypt.checkpw(oldPassword, user.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        user.setPassword(BCrypt.hashpw(newPassword));
        updateById(user);
    }

    public AdminUser requireById(Long id) {
        AdminUser user = getById(id);
        if (user == null) {
            throw new BusinessException("员工不存在");
        }
        return user;
    }

    /** 当前登录管理员信息（含门店名） */
    public AdminUser profile(Long id) {
        AdminUser user = requireById(id);
        fillShopName(List.of(user));
        return user;
    }

    public void fillShopName(List<AdminUser> users) {
        if (users == null || users.isEmpty()) return;
        List<Long> shopIds = users.stream().map(AdminUser::getShopId).filter(Objects::nonNull).distinct().toList();
        if (shopIds.isEmpty()) return;
        Map<Long, String> names = shopMapper.selectBatchIds(shopIds).stream()
                .collect(Collectors.toMap(Shop::getId, Shop::getName, (a, b) -> a));
        users.forEach(u -> u.setShopName(u.getShopId() == null ? null : names.get(u.getShopId())));
    }

    // ------------------------------------------------------------------ 内部

    /** 角色 / 门店赋值：ADMIN 强制本店且不能设 SUPER；SUPER 角色所属门店为 null；其他角色门店缺省取当前上下文 */
    private void applyRoleAndShop(AdminUser user, EmployeeDTO dto) {
        String role = StrUtil.blankToDefault(dto.getRole(), LoginHelper.ROLE_STAFF);
        if (LoginHelper.isSuper()) {
            if (LoginHelper.ROLE_SUPER.equals(role)) {
                user.setShopId(null);
            } else {
                Long shopId = dto.getShopId() == null ? ShopContext.get() : dto.getShopId();
                if (shopMapper.selectById(shopId) == null) {
                    throw new BusinessException("所属门店不存在");
                }
                user.setShopId(shopId);
            }
        } else {
            if (LoginHelper.ROLE_SUPER.equals(role)) {
                throw new BusinessException(Result.FORBIDDEN, "无权创建或设置总部账号");
            }
            user.setShopId(LoginHelper.adminShopId());
        }
        user.setRole(role);
    }

    /** 取员工并校验操作范围：非 SUPER 只能操作本店员工 */
    private AdminUser requireInScope(Long id) {
        AdminUser user = requireById(id);
        if (!LoginHelper.isSuper()) {
            if (LoginHelper.ROLE_SUPER.equals(user.getRole())
                    || !Objects.equals(user.getShopId(), LoginHelper.adminShopId())) {
                throw new BusinessException(Result.FORBIDDEN, "无权操作其他门店的员工");
            }
        }
        return user;
    }
}
