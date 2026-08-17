package com.eatnow.module.auth.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.eatnow.common.BusinessException;
import com.eatnow.common.LoginHelper;
import com.eatnow.config.AppProperties;
import com.eatnow.module.auth.dto.LoginVO;
import com.eatnow.module.auth.sms.SmsService;
import com.eatnow.module.employee.entity.AdminUser;
import com.eatnow.module.employee.service.EmployeeService;
import com.eatnow.module.rider.entity.Rider;
import com.eatnow.module.rider.service.RiderService;
import com.eatnow.module.user.entity.AppUser;
import com.eatnow.module.user.service.AppUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String WX_JSCODE2SESSION = "https://api.weixin.qq.com/sns/jscode2session";

    private final AppProperties appProperties;
    private final EmployeeService employeeService;
    private final AppUserService appUserService;
    private final RiderService riderService;
    private final SmsService smsService;

    /** 管理端账号密码登录 */
    public LoginVO<AdminUser> adminLogin(String username, String password) {
        AdminUser user = employeeService.getByUsername(username);
        if (user == null || !BCrypt.checkpw(password, user.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException("账号已被禁用");
        }
        user.setLastLoginTime(LocalDateTime.now());
        employeeService.updateById(user);
        String token = LoginHelper.loginAdmin(user.getId(), user.getRole(), user.getShopId());
        employeeService.fillShopName(List.of(user));
        return new LoginVO<>(token, user);
    }

    /** 发送短信验证码（mock：固定 123456；aliyun：随机 6 位） */
    public void sendSmsCode(String phone) {
        smsService.sendCode(phone);
    }

    /** 手机号验证码登录（自动注册） */
    public LoginVO<AppUser> loginByPhone(String phone, String code) {
        smsService.verify(phone, code);
        AppUser user = appUserService.findOrCreateByPhone(phone);
        checkUserStatus(user);
        return new LoginVO<>(LoginHelper.loginUser(user.getId()), user);
    }

    /** 骑手手机号验证码登录：骑手须已由商家录入且启用 */
    public LoginVO<Rider> riderLogin(String phone, String code) {
        smsService.verify(phone, code);
        Rider rider = riderService.getByPhone(phone);
        if (rider == null) {
            throw new BusinessException("该手机号未登记为骑手，请联系商家");
        }
        if (rider.getStatus() == null || rider.getStatus() != 1) {
            throw new BusinessException("骑手账号已被禁用");
        }
        riderService.fillShopName(List.of(rider));
        return new LoginVO<>(LoginHelper.loginRider(rider.getId()), rider);
    }

    /** 微信小程序登录：code → openid（mock 模式 openid = "mock_" + code） */
    public LoginVO<AppUser> wxLogin(String code, String nickname, String avatar) {
        String openid;
        if (appProperties.getWx().isMock()) {
            openid = "mock_" + code;
        } else {
            openid = fetchOpenid(code);
        }
        AppUser user = appUserService.findOrCreateByOpenid(openid, nickname, avatar);
        checkUserStatus(user);
        return new LoginVO<>(LoginHelper.loginUser(user.getId()), user);
    }

    private String fetchOpenid(String code) {
        AppProperties.Wx wx = appProperties.getWx();
        if (StrUtil.isBlank(wx.getAppid()) || StrUtil.isBlank(wx.getSecret())) {
            throw new BusinessException("未配置微信小程序 appid/secret");
        }
        String url = WX_JSCODE2SESSION + "?appid=" + wx.getAppid() + "&secret=" + wx.getSecret()
                + "&js_code=" + code + "&grant_type=authorization_code";
        String body = HttpUtil.get(url, 5000);
        JSONObject json = JSONUtil.parseObj(body);
        String openid = json.getStr("openid");
        if (StrUtil.isBlank(openid)) {
            log.warn("微信登录失败: {}", body);
            throw new BusinessException("微信登录失败：" + json.getStr("errmsg", "未知错误"));
        }
        return openid;
    }

    private void checkUserStatus(AppUser user) {
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException("账号已被禁用，请联系商家");
        }
    }
}
