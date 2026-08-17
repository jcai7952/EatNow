package com.eatnow.module.cart.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eatnow.module.cart.entity.CartItem;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CartItemMapper extends BaseMapper<CartItem> {
}
