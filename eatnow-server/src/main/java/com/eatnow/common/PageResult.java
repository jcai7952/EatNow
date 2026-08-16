package com.eatnow.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 分页结果 */
@Data
public class PageResult<T> {

    private long total;
    private List<T> list;

    public static <T> PageResult<T> of(IPage<T> page) {
        PageResult<T> r = new PageResult<>();
        r.total = page.getTotal();
        r.list = page.getRecords();
        return r;
    }

    public static <T> PageResult<T> of(long total, List<T> list) {
        PageResult<T> r = new PageResult<>();
        r.total = total;
        r.list = list;
        return r;
    }

    /** 分页结果元素类型转换 */
    public static <S, T> PageResult<T> of(IPage<S> page, Function<S, T> mapper) {
        return of(page.getTotal(), page.getRecords().stream().map(mapper).collect(Collectors.toList()));
    }
}
