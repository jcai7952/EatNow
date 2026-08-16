package com.eatnow.module.menu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eatnow.module.menu.entity.Dish;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DishMapper extends BaseMapper<Dish> {
}
