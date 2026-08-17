package com.eatnow.module.print.service;

import com.eatnow.module.order.mapper.OrderDetailMapper;
import com.eatnow.module.order.mapper.OrdersMapper;
import com.eatnow.module.print.mapper.PrintJobMapper;
import com.eatnow.module.shop.entity.Shop;
import com.eatnow.module.shop.mapper.ShopMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/** 日志打印机：不连接真实设备，小票内容写日志，print_job 记为成功 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "app.printer", name = "provider", havingValue = "log", matchIfMissing = true)
public class LogPrinterService extends AbstractPrinterService {

    public static final String PROVIDER = "log";

    public LogPrinterService(OrdersMapper ordersMapper, OrderDetailMapper orderDetailMapper,
                             ShopMapper shopMapper, PrintJobMapper printJobMapper) {
        super(ordersMapper, orderDetailMapper, shopMapper, printJobMapper);
    }

    @Override
    public String provider() {
        return PROVIDER;
    }

    @Override
    protected String doPrint(Shop shop, String content) {
        log.info("[PRINT-LOG] 门店 {} 小票:\n{}", shop == null ? "?" : shop.getName(),
                content.replace("<BR>", "\n").replaceAll("</?(CB|B|C|L|W|QR|RIGHT|BOLD)>", ""));
        return "ok(log)";
    }
}
