package com.eatnow.module.order.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;

/**
 * 每日取餐号序列。
 * 在同一事务中先 increment 再 current：InnoDB 行锁把并发的支付请求串行化，保证取餐号不重复。
 */
@Mapper
public interface DailySeqMapper {

    @Insert("INSERT INTO daily_seq (seq_date, seq) VALUES (#{date}, 1) ON DUPLICATE KEY UPDATE seq = seq + 1")
    int increment(@Param("date") LocalDate date);

    @Select("SELECT seq FROM daily_seq WHERE seq_date = #{date}")
    Integer current(@Param("date") LocalDate date);
}
