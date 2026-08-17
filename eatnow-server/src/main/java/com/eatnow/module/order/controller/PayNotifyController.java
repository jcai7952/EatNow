package com.eatnow.module.order.controller;

import com.eatnow.module.order.payment.WechatPaymentService;
import com.eatnow.module.order.service.OrderService;
import com.github.binarywang.wxpay.bean.notify.SignatureHeader;
import com.github.binarywang.wxpay.bean.notify.WxPayNotifyV3Result;
import com.github.binarywang.wxpay.bean.notify.WxPayRefundNotifyV3Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 微信支付回调（公开；微信服务器调用；响应格式按微信规范 {"code":"SUCCESS","message":"OK"}） */
@Slf4j
@Tag(name = "支付回调")
@RestController
@RequestMapping("/api/pay/wechat")
@RequiredArgsConstructor
public class PayNotifyController {

    private final ObjectProvider<WechatPaymentService> wechatPaymentService;
    private final OrderService orderService;

    @Operation(summary = "支付结果通知")
    @PostMapping("/notify")
    public ResponseEntity<Map<String, String>> payNotify(@RequestBody String body, HttpServletRequest request) {
        WechatPaymentService svc = wechatPaymentService.getIfAvailable();
        if (svc == null) {
            return fail("wechat pay disabled");
        }
        try {
            WxPayNotifyV3Result result = svc.parseOrderNotify(body, header(request));
            WxPayNotifyV3Result.DecryptNotifyResult r = result.getResult();
            log.info("[PAY-WECHAT] 支付回调 outTradeNo={} state={} transactionId={}", r.getOutTradeNo(), r.getTradeState(), r.getTransactionId());
            if ("SUCCESS".equalsIgnoreCase(r.getTradeState())) {
                orderService.markPaidByNotify(r.getOutTradeNo(), r.getTransactionId());
            }
            return ResponseEntity.ok(Map.of("code", "SUCCESS", "message", "OK"));
        } catch (Exception e) {
            log.error("[PAY-WECHAT] 支付回调处理失败", e);
            return fail(e.getMessage());
        }
    }

    @Operation(summary = "退款结果通知")
    @PostMapping("/refund-notify")
    public ResponseEntity<Map<String, String>> refundNotify(@RequestBody String body, HttpServletRequest request) {
        WechatPaymentService svc = wechatPaymentService.getIfAvailable();
        if (svc == null) {
            return fail("wechat pay disabled");
        }
        try {
            WxPayRefundNotifyV3Result result = svc.parseRefundNotify(body, header(request));
            WxPayRefundNotifyV3Result.DecryptNotifyResult r = result.getResult();
            log.info("[REFUND-WECHAT] 退款回调 outTradeNo={} status={}", r.getOutTradeNo(), r.getRefundStatus());
            if ("SUCCESS".equalsIgnoreCase(r.getRefundStatus())) {
                orderService.markRefundedByNotify(r.getOutTradeNo());
            }
            return ResponseEntity.ok(Map.of("code", "SUCCESS", "message", "OK"));
        } catch (Exception e) {
            log.error("[REFUND-WECHAT] 退款回调处理失败", e);
            return fail(e.getMessage());
        }
    }

    private static SignatureHeader header(HttpServletRequest request) {
        SignatureHeader h = new SignatureHeader();
        h.setTimeStamp(request.getHeader("Wechatpay-Timestamp"));
        h.setNonce(request.getHeader("Wechatpay-Nonce"));
        h.setSerial(request.getHeader("Wechatpay-Serial"));
        h.setSignature(request.getHeader("Wechatpay-Signature"));
        return h;
    }

    private static ResponseEntity<Map<String, String>> fail(String msg) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("code", "FAIL", "message", msg == null ? "error" : msg));
    }
}
