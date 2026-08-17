package com.eatnow.module.print.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 打印记录 */
@Data
@TableName("print_job")
public class PrintJob implements Serializable {

    public static final int STATUS_PENDING = 0;
    public static final int STATUS_SUCCESS = 1;
    public static final int STATUS_FAILED = 2;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long shopId;
    /** 测试打印为 null */
    private Long orderId;
    private String content;
    /** 0待打印 1成功 2失败 */
    private Integer status;
    /** log / feieyun */
    private String provider;
    private String response;
    private LocalDateTime createTime;

    @TableField(exist = false)
    private String orderNo;
}
