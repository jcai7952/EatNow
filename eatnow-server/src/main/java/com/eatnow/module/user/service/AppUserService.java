package com.eatnow.module.user.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.eatnow.common.BusinessException;
import com.eatnow.common.PageQuery;
import com.eatnow.common.PageResult;
import com.eatnow.module.user.entity.AppUser;
import com.eatnow.module.user.mapper.AppUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AppUserService extends ServiceImpl<AppUserMapper, AppUser> {

    public AppUser getByOpenid(String openid) {
        return lambdaQuery().eq(AppUser::getOpenid, openid).one();
    }

    public AppUser getByPhone(String phone) {
        return lambdaQuery().eq(AppUser::getPhone, phone).one();
    }

    /** 微信登录：按 openid 找/建 */
    public AppUser findOrCreateByOpenid(String openid, String nickname, String avatar) {
        AppUser user = getByOpenid(openid);
        if (user == null) {
            user = new AppUser();
            user.setOpenid(openid);
            user.setNickname(StrUtil.blankToDefault(nickname, "微信用户" + StrUtil.subSuf(openid, Math.max(0, openid.length() - 4))));
            user.setAvatar(avatar);
            user.setGender(0);
            user.setStatus(1);
        } else {
            if (StrUtil.isNotBlank(nickname)) user.setNickname(nickname);
            if (StrUtil.isNotBlank(avatar)) user.setAvatar(avatar);
        }
        user.setLastLoginTime(LocalDateTime.now());
        saveOrUpdate(user);
        return user;
    }

    /** 手机号登录：按手机号找/建 */
    public AppUser findOrCreateByPhone(String phone) {
        AppUser user = getByPhone(phone);
        if (user == null) {
            user = new AppUser();
            user.setPhone(phone);
            user.setNickname("用户" + phone.substring(7));
            user.setGender(0);
            user.setStatus(1);
        }
        user.setLastLoginTime(LocalDateTime.now());
        saveOrUpdate(user);
        return user;
    }

    public AppUser requireById(Long id) {
        AppUser user = getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        return user;
    }

    public void updateProfile(Long id, String nickname, String avatar, Integer gender, String phone) {
        AppUser user = requireById(id);
        if (StrUtil.isNotBlank(nickname)) user.setNickname(nickname);
        if (StrUtil.isNotBlank(avatar)) user.setAvatar(avatar);
        if (gender != null) user.setGender(gender);
        if (StrUtil.isNotBlank(phone)) {
            AppUser exists = getByPhone(phone);
            if (exists != null && !exists.getId().equals(id)) {
                throw new BusinessException("该手机号已被其他账号绑定");
            }
            user.setPhone(phone);
        }
        updateById(user);
    }

    public PageResult<AppUser> page(PageQuery query, String keyword) {
        LambdaQueryWrapper<AppUser> wrapper = new LambdaQueryWrapper<AppUser>()
                .and(StrUtil.isNotBlank(keyword), w -> w.like(AppUser::getNickname, keyword)
                        .or().like(AppUser::getPhone, keyword))
                .orderByDesc(AppUser::getCreateTime);
        Page<AppUser> page = page(query.toPage(), wrapper);
        return PageResult.of(page);
    }

    public void updateStatus(Long id, Integer status) {
        AppUser user = requireById(id);
        user.setStatus(status);
        updateById(user);
    }
}
