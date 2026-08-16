package com.eatnow.common;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;

/** 分页查询基类 */
@Data
public class PageQuery {

    private long pageNum = 1;
    private long pageSize = 10;

    public <T> Page<T> toPage() {
        long size = Math.min(Math.max(pageSize, 1), 100);
        return new Page<>(Math.max(pageNum, 1), size);
    }
}
