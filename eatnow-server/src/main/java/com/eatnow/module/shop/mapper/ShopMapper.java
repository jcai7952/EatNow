package com.eatnow.module.shop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eatnow.module.shop.entity.Shop;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface ShopMapper extends BaseMapper<Shop> {

    /** 各门店显示中评价的均分与数量 */
    @Select("""
            <script>
            SELECT shop_id AS shopId, ROUND(AVG(rating), 1) AS rating, COUNT(*) AS reviewCount
            FROM order_review
            WHERE status = 1 AND shop_id IN
            <foreach collection="shopIds" item="id" open="(" separator="," close=")">#{id}</foreach>
            GROUP BY shop_id
            </script>
            """)
    List<Map<String, Object>> selectRatings(@Param("shopIds") List<Long> shopIds);
}
