package com.eatnow.module.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eatnow.module.user.entity.AppUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface AppUserMapper extends BaseMapper<AppUser> {

    /** 原子增减积分：delta 为负时要求余额充足（影响行数 0 表示余额不足） */
    @Update("UPDATE app_user SET points = points + #{delta} WHERE id = #{id} AND points + #{delta} >= 0")
    int changePoints(@Param("id") Long id, @Param("delta") int delta);
}
