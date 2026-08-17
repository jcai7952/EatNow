package com.eatnow.module.print.service;

import java.util.Map;

/**
 * 云打印适配层：LogPrinterService（仅记录日志）/ FeieyunPrinterService（飞鹅云），
 * 由 app.printer.provider 选择。
 */
public interface PrinterService {

    /** log / feieyun */
    String provider();

    /** 打印订单小票（异步；结果写入 print_job） */
    void printOrder(Long orderId);

    /** 测试打印（同步）→ {provider, status, response} */
    Map<String, Object> printTest(Long shopId);
}
