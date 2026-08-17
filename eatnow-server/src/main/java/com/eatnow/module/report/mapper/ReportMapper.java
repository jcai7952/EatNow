package com.eatnow.module.report.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** 统计报表 SQL（营业额口径：pay_status = 1 已支付且未退款；全部按门店 shop_id 过滤） */
@Mapper
public interface ReportMapper {

    /** 今日概览 */
    @Select("""
            SELECT IFNULL(SUM(CASE WHEN pay_status = 1 THEN total_amount END), 0)      AS turnover,
                   COUNT(*)                                                             AS orderCount,
                   IFNULL(SUM(status IN (2, 3, 4, 5)), 0)                              AS validOrderCount,
                   IFNULL(SUM(pay_status = 1), 0)                                       AS paidCount,
                   IFNULL(SUM(status = 6), 0)                                           AS cancelledCount
            FROM orders
            WHERE shop_id = #{shopId} AND create_time >= #{begin} AND create_time < #{end}
            """)
    Map<String, Object> overview(@Param("shopId") Long shopId, @Param("begin") LocalDateTime begin, @Param("end") LocalDateTime end);

    /** 新增顾客数（顾客为全平台共享，不分门店） */
    @Select("SELECT COUNT(*) FROM app_user WHERE create_time >= #{begin} AND create_time < #{end}")
    long newUsers(@Param("begin") LocalDateTime begin, @Param("end") LocalDateTime end);

    /** 按天营业额（按支付时间归属） */
    @Select("""
            SELECT DATE_FORMAT(pay_time, '%Y-%m-%d') AS day,
                   IFNULL(SUM(total_amount), 0)      AS turnover,
                   COUNT(*)                          AS orderCount
            FROM orders
            WHERE shop_id = #{shopId} AND pay_status = 1 AND pay_time >= #{begin} AND pay_time < #{end}
            GROUP BY DATE_FORMAT(pay_time, '%Y-%m-%d')
            ORDER BY day
            """)
    List<Map<String, Object>> turnoverByDay(@Param("shopId") Long shopId, @Param("begin") LocalDateTime begin, @Param("end") LocalDateTime end);

    /** 订单类型分布 */
    @Select("""
            SELECT order_type AS orderType, COUNT(*) AS orderCount, IFNULL(SUM(total_amount), 0) AS turnover
            FROM orders
            WHERE shop_id = #{shopId} AND pay_status = 1 AND pay_time >= #{begin} AND pay_time < #{end}
            GROUP BY order_type
            ORDER BY order_type
            """)
    List<Map<String, Object>> orderTypeStats(@Param("shopId") Long shopId, @Param("begin") LocalDateTime begin, @Param("end") LocalDateTime end);

    /** 菜品/套餐销量 TOP */
    @Select("""
            SELECT d.name AS name, SUM(d.number) AS number, IFNULL(SUM(d.total_price), 0) AS amount
            FROM order_detail d
            JOIN orders o ON o.id = d.order_id
            WHERE o.shop_id = #{shopId} AND o.pay_status = 1 AND o.pay_time >= #{begin} AND o.pay_time < #{end}
            GROUP BY d.name
            ORDER BY number DESC, amount DESC
            LIMIT #{limit}
            """)
    List<Map<String, Object>> topDishes(@Param("shopId") Long shopId, @Param("begin") LocalDateTime begin, @Param("end") LocalDateTime end, @Param("limit") int limit);

    /** 各状态订单数量（全量） */
    @Select("SELECT status, COUNT(*) AS cnt FROM orders WHERE shop_id = #{shopId} GROUP BY status")
    List<Map<String, Object>> statusCounts(@Param("shopId") Long shopId);
}
