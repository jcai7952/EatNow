package com.eatnow.module.print.service;

import cn.hutool.core.util.StrUtil;
import com.eatnow.common.enums.OrderType;
import com.eatnow.module.order.entity.OrderDetail;
import com.eatnow.module.order.entity.Orders;
import com.eatnow.module.shop.entity.Shop;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 58mm 小票文本（飞鹅云标签：<CB>居中放大</CB> <B>放大</B> <BR> 换行；每行约 32 个半角字符）。
 */
public final class TicketBuilder {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int LINE_WIDTH = 32;
    private static final String LINE = "--------------------------------";

    private TicketBuilder() {
    }

    public static String build(Orders order, List<OrderDetail> details, Shop shop) {
        StringBuilder sb = new StringBuilder();
        sb.append("<CB>").append(shop == null ? "EatNow" : shop.getName()).append("</CB><BR>");
        OrderType type = OrderType.of(order.getOrderType());
        String typeLabel = type == null ? "" : type.getLabel();
        if (type == OrderType.DINE_IN) {
            sb.append("<B>").append(typeLabel).append("  桌号:").append(nvl(order.getTableNo())).append("</B><BR>");
        } else {
            sb.append("<B>").append(typeLabel).append("  取餐号:").append(nvl(order.getPickupCode())).append("</B><BR>");
        }
        sb.append("单号:").append(order.getOrderNo()).append("<BR>");
        if (order.getPayTime() != null) {
            sb.append("支付:").append(order.getPayTime().format(TIME_FMT)).append("<BR>");
        }
        if (order.getExpectedTime() != null) {
            sb.append("期望时间:").append(order.getExpectedTime().format(TIME_FMT)).append("<BR>");
        }
        sb.append(LINE).append("<BR>");
        sb.append(padRight("品名", 16)).append(padLeft("数量", 6)).append(padLeft("金额", 10)).append("<BR>");
        sb.append(LINE).append("<BR>");
        if (details != null) {
            for (OrderDetail d : details) {
                String name = d.getName();
                if (StrUtil.isNotBlank(d.getFlavor())) {
                    name = name + "(" + d.getFlavor() + ")";
                }
                sb.append(padRight(name, 16))
                        .append(padLeft("x" + d.getNumber(), 6))
                        .append(padLeft(money(d.getTotalPrice()), 10))
                        .append("<BR>");
            }
        }
        sb.append(LINE).append("<BR>");
        sb.append(kv("商品金额", money(order.getAmount())));
        if (isPositive(order.getPackingFee())) sb.append(kv("打包费", money(order.getPackingFee())));
        if (isPositive(order.getDeliveryFee())) sb.append(kv("配送费", money(order.getDeliveryFee())));
        if (isPositive(order.getCouponAmount())) sb.append(kv("优惠券", "-" + money(order.getCouponAmount())));
        if (isPositive(order.getPointsAmount())) sb.append(kv("积分抵扣", "-" + money(order.getPointsAmount())));
        sb.append("<B>").append(kv("实付", money(order.getTotalAmount()))).append("</B>");
        sb.append(LINE).append("<BR>");
        if (type == OrderType.DELIVERY) {
            sb.append("收货人:").append(nvl(order.getConsignee())).append(" ").append(nvl(order.getPhone())).append("<BR>");
            sb.append("地址:").append(nvl(order.getAddress())).append("<BR>");
        } else if (StrUtil.isNotBlank(order.getPhone())) {
            sb.append("电话:").append(order.getPhone()).append("<BR>");
        }
        if (order.getTablewareNumber() != null) {
            sb.append("餐具:").append(order.getTablewareNumber() < 0 ? "按餐量" : order.getTablewareNumber() + " 份").append("<BR>");
        }
        if (StrUtil.isNotBlank(order.getRemark())) {
            sb.append("<B>备注:").append(order.getRemark()).append("</B><BR>");
        }
        sb.append("打印时间:").append(LocalDateTime.now().format(TIME_FMT)).append("<BR>");
        if (shop != null && StrUtil.isNotBlank(shop.getPhone())) {
            sb.append("门店电话:").append(shop.getPhone()).append("<BR>");
        }
        sb.append("<BR>");
        return sb.toString();
    }

    /** 测试小票 */
    public static String buildTest(Shop shop) {
        return "<CB>" + (shop == null ? "EatNow" : shop.getName()) + "</CB><BR>"
                + "<B>打印机测试</B><BR>"
                + LINE + "<BR>"
                + "如您看到此小票，说明云打印机已连接成功。<BR>"
                + "时间:" + LocalDateTime.now().format(TIME_FMT) + "<BR><BR>";
    }

    private static String kv(String k, String v) {
        return padRight(k, LINE_WIDTH - displayWidth(v)) + v + "<BR>";
    }

    private static String money(BigDecimal v) {
        return v == null ? "0.00" : v.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }

    private static boolean isPositive(BigDecimal v) {
        return v != null && v.signum() > 0;
    }

    private static String nvl(String s) {
        return s == null ? "" : s;
    }

    /** 中文按 2 个半角宽度计算 */
    private static int displayWidth(String s) {
        int w = 0;
        for (char c : s.toCharArray()) {
            w += c > 0x7F ? 2 : 1;
        }
        return w;
    }

    private static String padRight(String s, int width) {
        StringBuilder sb = new StringBuilder();
        int w = 0;
        for (char c : s.toCharArray()) {
            int cw = c > 0x7F ? 2 : 1;
            if (w + cw > width) break;
            sb.append(c);
            w += cw;
        }
        while (w < width) {
            sb.append(' ');
            w++;
        }
        return sb.toString();
    }

    private static String padLeft(String s, int width) {
        int w = displayWidth(s);
        StringBuilder sb = new StringBuilder();
        while (w < width) {
            sb.append(' ');
            w++;
        }
        return sb.append(s).toString();
    }
}
