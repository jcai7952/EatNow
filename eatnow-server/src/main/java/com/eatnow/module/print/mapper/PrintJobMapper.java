package com.eatnow.module.print.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eatnow.module.print.entity.PrintJob;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PrintJobMapper extends BaseMapper<PrintJob> {
}
