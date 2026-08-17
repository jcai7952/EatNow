package com.eatnow.module.order.payment;

import cn.hutool.core.util.StrUtil;
import com.eatnow.common.BusinessException;
import com.eatnow.config.AppProperties;
import com.eatnow.module.order.entity.Orders;
import com.github.binarywang.wxpay.bean.notify.SignatureHeader;
import com.github.binarywang.wxpay.bean.notify.WxPayNotifyV3Result;
import com.github.binarywang.wxpay.bean.notify.WxPayRefundNotifyV3Result;
import com.github.binarywang.wxpay.bean.request.WxPayRefundV3Request;
import com.github.binarywang.wxpay.bean.request.WxPayUnifiedOrderV3Request;
import com.github.binarywang.wxpay.bean.result.WxPayRefundV3Result;
import com.github.binarywang.wxpay.bean.result.WxPayUnifiedOrderV3Result;
import com.github.binarywang.wxpay.bean.result.enums.TradeTypeEnum;
import com.github.binarywang.wxpay.config.WxPayConfig;
import com.github.binarywang.wxpay.exception.WxPayException;
import com.github.binarywang.wxpay.service.WxPayService;
import com.github.binarywang.wxpay.service.impl.WxPayServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 微信支付 V3（JSAPI）：createOrderV3 预下单 → 小程序 requestPayment → /api/pay/wechat/notify 回调置已支付；退款 refundV3。
 * 依赖 weixin-java-pay；配置 app.pay.wechat.*（appid / mchId / apiV3Key / privateKeyPath / privateCertPath / notifyUrl）。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "app.pay", name = "provider", havingValue = "wechat")
public class WechatPaymentService implements PaymentService {

    public static final String PROVIDER = "wechat";

    private final AppProperties.Pay.Wechat cfg;
    private volatile WxPayService wxPayService;

    public WechatPaymentService(AppProperties appProperties) {
        this.cfg = appProperties.getPay().getWechat();
    }

    @Override
    public String provider() {
        return PROVIDER;
    }

    @Override
    public Map<String, Object> prepay(Orders order, String openid) {
        if (StrUtil.isBlank(openid)) {
            throw new BusinessException("请使用微信登录后支付");
        }
        WxPayUnifiedOrderV3Request request = new WxPayUnifiedOrderV3Request();
        request.setAppid(cfg.getAppid());
        request.setMchid(cfg.getMchId());
        request.setDescription(StrUtil.maxLength("EatNow 订单 " + order.getOrderNo(), 120));
        request.setOutTradeNo(order.getOrderNo());
        request.setNotifyUrl(cfg.getNotifyUrl());
        request.setAttach(String.valueOf(order.getId()));
        WxPayUnifiedOrderV3Request.Amount amount = new WxPayUnifiedOrderV3Request.Amount();
        amount.setTotal(toFen(order.getTotalAmount()));
        amount.setCurrency("CNY");
        request.setAmount(amount);
        WxPayUnifiedOrderV3Request.Payer payer = new WxPayUnifiedOrderV3Request.Payer();
        payer.setOpenid(openid);
        request.setPayer(payer);
        try {
            WxPayUnifiedOrderV3Result.JsapiResult r = service().createOrderV3(TradeTypeEnum.JSAPI, request);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("provider", PROVIDER);
            m.put("paid", false);
            m.put("appId", r.getAppId());
            m.put("timeStamp", r.getTimeStamp());
            m.put("nonceStr", r.getNonceStr());
            m.put("package", r.getPackageValue());
            m.put("signType", r.getSignType());
            m.put("paySign", r.getPaySign());
            return m;
        } catch (WxPayException e) {
            log.error("[PAY-WECHAT] 预下单失败 订单 {}: {}", order.getOrderNo(), e.getMessage());
            throw new BusinessException("微信下单失败：" + StrUtil.blankToDefault(e.getErrCodeDes(), e.getMessage()));
        }
    }

    @Override
    public PayResult refund(Orders order) {
        WxPayRefundV3Request request = new WxPayRefundV3Request();
        request.setOutTradeNo(order.getOrderNo());
        request.setOutRefundNo("R" + order.getOrderNo());
        request.setReason("订单取消退款");
        WxPayRefundV3Request.Amount amount = new WxPayRefundV3Request.Amount();
        int fen = toFen(order.getTotalAmount());
        amount.setRefund(fen);
        amount.setTotal(fen);
        amount.setCurrency("CNY");
        request.setAmount(amount);
        try {
            WxPayRefundV3Result r = service().refundV3(request);
            log.info("[REFUND-WECHAT] 订单 {} 退款单 {} 状态 {}", order.getOrderNo(), r.getRefundId(), r.getStatus());
            if ("ABNORMAL".equalsIgnoreCase(r.getStatus()) || "CLOSED".equalsIgnoreCase(r.getStatus())) {
                throw new BusinessException("微信退款失败：" + r.getStatus());
            }
            return new PayResult(true, StrUtil.blankToDefault(r.getRefundId(), r.getOutRefundNo()), PROVIDER);
        } catch (WxPayException e) {
            log.error("[REFUND-WECHAT] 订单 {} 退款失败: {}", order.getOrderNo(), e.getMessage());
            throw new BusinessException("微信退款失败：" + StrUtil.blankToDefault(e.getErrCodeDes(), e.getMessage()));
        }
    }

    /** 解析支付结果回调（验签 + 解密） */
    public WxPayNotifyV3Result parseOrderNotify(String body, SignatureHeader header) throws WxPayException {
        return service().parseOrderNotifyV3Result(body, header);
    }

    /** 解析退款结果回调 */
    public WxPayRefundNotifyV3Result parseRefundNotify(String body, SignatureHeader header) throws WxPayException {
        return service().parseRefundNotifyV3Result(body, header);
    }

    private WxPayService service() {
        if (wxPayService == null) {
            synchronized (this) {
                if (wxPayService == null) {
                    if (StrUtil.hasBlank(cfg.getAppid(), cfg.getMchId(), cfg.getApiV3Key(), cfg.getPrivateKeyPath(), cfg.getPrivateCertPath())) {
                        throw new BusinessException("微信支付未配置完整（appid/mchId/apiV3Key/privateKeyPath/privateCertPath）");
                    }
                    WxPayConfig config = new WxPayConfig();
                    config.setAppId(cfg.getAppid());
                    config.setMchId(cfg.getMchId());
                    config.setApiV3Key(cfg.getApiV3Key());
                    config.setPrivateKeyPath(cfg.getPrivateKeyPath());
                    config.setPrivateCertPath(cfg.getPrivateCertPath());
                    config.setNotifyUrl(cfg.getNotifyUrl());
                    WxPayService s = new WxPayServiceImpl();
                    s.setConfig(config);
                    wxPayService = s;
                }
            }
        }
        return wxPayService;
    }

    private static int toFen(BigDecimal yuan) {
        return yuan == null ? 0 : yuan.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).intValue();
    }
}
