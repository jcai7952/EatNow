package com.eatnow.config;

import cn.hutool.crypto.digest.BCrypt;
import com.eatnow.module.employee.entity.AdminUser;
import com.eatnow.module.employee.mapper.AdminUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 启动时把 admin_user 中的明文密码（种子数据 / 手工修改）升级为 BCrypt。
 * 判定规则：不以 "$2a$" / "$2b$" / "$2y$" 开头即视为明文。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PasswordUpgradeRunner implements ApplicationRunner {

    private final AdminUserMapper adminUserMapper;

    @Override
    public void run(ApplicationArguments args) {
        List<AdminUser> users = adminUserMapper.selectList(null);
        int upgraded = 0;
        for (AdminUser user : users) {
            String pwd = user.getPassword();
            if (pwd != null && !pwd.startsWith("$2a$") && !pwd.startsWith("$2b$") && !pwd.startsWith("$2y$")) {
                user.setPassword(BCrypt.hashpw(pwd));
                adminUserMapper.updateById(user);
                upgraded++;
            }
        }
        if (upgraded > 0) {
            log.info("已将 {} 个管理员明文密码升级为 BCrypt", upgraded);
        }
    }
}
