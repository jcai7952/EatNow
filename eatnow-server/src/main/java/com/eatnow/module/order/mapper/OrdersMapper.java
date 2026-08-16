package com.eatnow.module.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eatnow.module.order.entity.Orders;
import com.eatnow.module.order.vo.OrderStatsVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OrdersMapper extends BaseMapper<Orders> {

    /** 看板统计：待接单/制作中/已出餐 数量 + 今日订单数 */
    @Select("""
            SELECT IFNULL(SUM(status = 2), 0) AS toBeAccepted,
                   IFNULL(SUM(status = 3), 0) AS inProgress,
                   IFNULL(SUM(status = 4), 0) AS ready,
                   IFNULL(SUM(DATE(create_time) = CURDATE()), 0) AS todayCount,
                   IFNULL(SUM(status = 1), 0) AS pendingPayment
            FROM orders
            """)
    OrderStatsVO selectStats();
}
