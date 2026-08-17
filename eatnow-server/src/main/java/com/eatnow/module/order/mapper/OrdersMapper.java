package com.eatnow.module.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eatnow.module.order.entity.Orders;
import com.eatnow.module.order.vo.OrderStatsVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.Map;

@Mapper
public interface OrdersMapper extends BaseMapper<Orders> {

    /** 看板统计（按门店）：待接单/制作中/已出餐 数量 + 今日订单数 */
    @Select("""
            SELECT IFNULL(SUM(status = 2), 0) AS toBeAccepted,
                   IFNULL(SUM(status = 3), 0) AS inProgress,
                   IFNULL(SUM(status = 4), 0) AS ready,
                   IFNULL(SUM(DATE(create_time) = CURDATE()), 0) AS todayCount,
                   IFNULL(SUM(status = 1), 0) AS pendingPayment
            FROM orders
            WHERE shop_id = #{shopId}
            """)
    OrderStatsVO selectStats(@Param("shopId") Long shopId);

    /** 骑手统计：今日已送达数与金额、进行中数 */
    @Select("""
            SELECT IFNULL(SUM(delivery_status = 3 AND deliver_time >= #{todayStart}), 0)              AS todayDelivered,
                   IFNULL(SUM(CASE WHEN delivery_status = 3 AND deliver_time >= #{todayStart} THEN total_amount END), 0) AS todayAmount,
                   IFNULL(SUM(delivery_status IN (1, 2)), 0)                                              AS doing
            FROM orders
            WHERE rider_id = #{riderId}
            """)
    Map<String, Object> selectRiderStats(@Param("riderId") Long riderId, @Param("todayStart") LocalDateTime todayStart);
}
