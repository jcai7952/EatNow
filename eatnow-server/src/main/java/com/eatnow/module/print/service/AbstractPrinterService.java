package com.eatnow.module.print.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.eatnow.module.order.entity.OrderDetail;
import com.eatnow.module.order.entity.Orders;
import com.eatnow.module.order.mapper.OrderDetailMapper;
import com.eatnow.module.order.mapper.OrdersMapper;
import com.eatnow.module.print.entity.PrintJob;
import com.eatnow.module.print.mapper.PrintJobMapper;
import com.eatnow.module.shop.entity.Shop;
import com.eatnow.module.shop.mapper.ShopMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 打印公共流程：组装小票 → 调用具体打印机 → 记录 print_job */
@Slf4j
@RequiredArgsConstructor
public abstract class AbstractPrinterService implements PrinterService {

    protected final OrdersMapper ordersMapper;
    protected final OrderDetailMapper orderDetailMapper;
    protected final ShopMapper shopMapper;
    protected final PrintJobMapper printJobMapper;

    /** 实际打印；成功返回打印机响应，失败抛异常 */
    protected abstract String doPrint(Shop shop, String content) throws Exception;

    @Async
    @Override
    public void printOrder(Long orderId) {
        Orders order = ordersMapper.selectById(orderId);
        if (order == null) {
            log.warn("[PRINT] 订单 {} 不存在，跳过打印", orderId);
            return;
        }
        List<OrderDetail> details = orderDetailMapper.selectList(new LambdaQueryWrapper<OrderDetail>().eq(OrderDetail::getOrderId, orderId));
        Shop shop = shopMapper.selectById(order.getShopId());
        String content = TicketBuilder.build(order, details, shop);
        print(shop, order.getShopId(), orderId, content);
    }

    @Override
    public Map<String, Object> printTest(Long shopId) {
        Shop shop = shopMapper.selectById(shopId);
        String content = TicketBuilder.buildTest(shop);
        PrintJob job = print(shop, shopId, null, content);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("provider", provider());
        r.put("status", job.getStatus());
        r.put("response", job.getResponse());
        return r;
    }

    protected PrintJob print(Shop shop, Long shopId, Long orderId, String content) {
        PrintJob job = new PrintJob();
        job.setShopId(shopId);
        job.setOrderId(orderId);
        job.setContent(content);
        job.setProvider(provider());
        job.setCreateTime(LocalDateTime.now());
        try {
            String response = doPrint(shop, content);
            job.setStatus(PrintJob.STATUS_SUCCESS);
            job.setResponse(StrUtil.maxLength(StrUtil.blankToDefault(response, "ok"), 250));
        } catch (Exception e) {
            log.warn("[PRINT-{}] 门店 {} 订单 {} 打印失败: {}", provider(), shopId, orderId, e.getMessage());
            job.setStatus(PrintJob.STATUS_FAILED);
            job.setResponse(StrUtil.maxLength(StrUtil.blankToDefault(e.getMessage(), e.getClass().getSimpleName()), 250));
        }
        printJobMapper.insert(job);
        return job;
    }
}
