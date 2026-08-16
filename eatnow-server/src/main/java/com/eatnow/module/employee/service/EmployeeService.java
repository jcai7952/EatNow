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
import com.eatnow.module.employee.dto.EmployeeDTO;
import com.eatnow.module.employee.entity.AdminUser;
import com.eatnow.module.employee.mapper.AdminUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmployeeService extends ServiceImpl<AdminUserMapper, AdminUser> {

    public static final String DEFAULT_PASSWORD = "123456";

    public AdminUser getByUsername(String username) {
        return lambdaQuery().eq(AdminUser::getUsername, username).one();
    }

    public PageResult<AdminUser> page(PageQuery query, String keyword) {
        LambdaQueryWrapper<AdminUser> wrapper = new LambdaQueryWrapper<AdminUser>()
                .and(StrUtil.isNotBlank(keyword), w -> w.like(AdminUser::getUsername, keyword)
                        .or().like(AdminUser::getName, keyword)
                        .or().like(AdminUser::getPhone, keyword))
                .orderByAsc(AdminUser::getCreateTime);
        Page<AdminUser> page = page(query.toPage(), wrapper);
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
        user.setRole(dto.getRole());
        user.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        save(user);
        return user;
    }

    public void update(Long id, EmployeeDTO dto) {
        AdminUser user = requireById(id);
        AdminUser exists = getByUsername(dto.getUsername());
        if (exists != null && !exists.getId().equals(id)) {
            throw new BusinessException("登录名已存在");
        }
        user.setUsername(dto.getUsername());
        user.setName(dto.getName());
        user.setPhone(dto.getPhone());
        user.setAvatar(dto.getAvatar());
        user.setRole(dto.getRole());
        if (dto.getStatus() != null) {
            user.setStatus(dto.getStatus());
        }
        if (StrUtil.isNotBlank(dto.getPassword())) {
            user.setPassword(BCrypt.hashpw(dto.getPassword()));
        }
        updateById(user);
    }

    public void updateStatus(Long id, Integer status) {
        AdminUser user = requireById(id);
        if (user.getId().equals(LoginHelper.adminId()) && status == 0) {
            throw new BusinessException("不能禁用当前登录账号");
        }
        user.setStatus(status);
        updateById(user);
    }

    public void resetPassword(Long id) {
        AdminUser user = requireById(id);
        user.setPassword(BCrypt.hashpw(DEFAULT_PASSWORD));
        updateById(user);
    }

    public void delete(Long id) {
        AdminUser user = requireById(id);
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
}
