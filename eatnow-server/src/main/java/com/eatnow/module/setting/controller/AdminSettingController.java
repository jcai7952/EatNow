package com.eatnow.module.setting.controller;

import com.eatnow.common.Result;
import com.eatnow.config.AppProperties;
import com.eatnow.module.setting.service.SettingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/** 系统设置（SUPER，路由鉴权见 SaTokenConfig） */
@Tag(name = "管理端-系统设置")
@RestController
@RequestMapping("/api/admin/setting")
@RequiredArgsConstructor
public class AdminSettingController {

    private final SettingService settingService;
    private final AppProperties appProperties;

    @Operation(summary = "全部设置 → {key: value}")
    @GetMapping
    public Result<Map<String, String>> all() {
        return Result.ok(settingService.all());
    }

    @Operation(summary = "保存设置 {key: value}（SUPER）")
    @PutMapping
    public Result<Map<String, String>> save(@RequestBody Map<String, String> body) {
        settingService.saveAll(body);
        return Result.ok(settingService.all());
    }

    @Operation(summary = "第三方服务提供方 → {pay, sms, printer}")
    @GetMapping("/providers")
    public Result<Map<String, String>> providers() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("pay", appProperties.getPay().getProvider());
        m.put("sms", appProperties.getSms().getProvider());
        m.put("printer", appProperties.getPrinter().getProvider());
        return Result.ok(m);
    }
}
