package com.eatnow.module.order.controller;

import com.eatnow.common.Result;
import com.eatnow.module.order.payment.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "顾客端-支付")
@RestController
@RequestMapping("/api/app/pay")
@RequiredArgsConstructor
public class AppPayController {

    private final PaymentService paymentService;

    @Operation(summary = "当前支付渠道（公开）→ {provider: mock|wechat}")
    @GetMapping("/provider")
    public Result<Map<String, String>> provider() {
        return Result.ok(Map.of("provider", paymentService.provider()));
    }
}
