package com.eatnow.module.print.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.eatnow.config.AppProperties;
import com.eatnow.module.order.mapper.OrderDetailMapper;
import com.eatnow.module.order.mapper.OrdersMapper;
import com.eatnow.module.print.mapper.PrintJobMapper;
import com.eatnow.module.shop.entity.Shop;
import com.eatnow.module.shop.mapper.ShopMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 飞鹅云打印机（Open_printMsg）：
 * POST {url} 表单 user, stime, sig=SHA1(user+ukey+stime), apiname, sn, content, times；返回 {"ret":0,...} 为成功。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "app.printer", name = "provider", havingValue = "feieyun")
public class FeieyunPrinterService extends AbstractPrinterService {

    public static final String PROVIDER = "feieyun";

    private final AppProperties appProperties;

    public FeieyunPrinterService(OrdersMapper ordersMapper, OrderDetailMapper orderDetailMapper,
                                 ShopMapper shopMapper, PrintJobMapper printJobMapper, AppProperties appProperties) {
        super(ordersMapper, orderDetailMapper, shopMapper, printJobMapper);
        this.appProperties = appProperties;
    }

    @Override
    public String provider() {
        return PROVIDER;
    }

    @Override
    protected String doPrint(Shop shop, String content) {
        AppProperties.Printer.Feieyun cfg = appProperties.getPrinter().getFeieyun();
        if (StrUtil.isBlank(cfg.getUser()) || StrUtil.isBlank(cfg.getUkey())) {
            throw new IllegalStateException("未配置飞鹅云 user/ukey");
        }
        if (shop == null || StrUtil.isBlank(shop.getPrinterSn())) {
            throw new IllegalStateException("门店未配置打印机 SN");
        }
        String stime = String.valueOf(System.currentTimeMillis() / 1000);
        Map<String, Object> form = new HashMap<>();
        form.put("user", cfg.getUser());
        form.put("stime", stime);
        form.put("sig", SecureUtil.sha1(cfg.getUser() + cfg.getUkey() + stime));
        form.put("apiname", "Open_printMsg");
        form.put("sn", shop.getPrinterSn().trim());
        form.put("content", content);
        form.put("times", 1);
        String body = HttpUtil.post(cfg.getUrl(), form, 10_000);
        log.info("[PRINT-FEIEYUN] sn={} 响应: {}", shop.getPrinterSn(), body);
        JSONObject json = JSONUtil.parseObj(body);
        Integer ret = json.getInt("ret");
        if (ret == null || ret != 0) {
            throw new IllegalStateException("飞鹅云返回 ret=" + ret + " msg=" + json.getStr("msg"));
        }
        return body;
    }
}
