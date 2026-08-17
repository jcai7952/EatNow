package com.eatnow.module.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/** 顾客提交评价 */
@Data
public class ReviewDTO {

    @NotNull(message = "orderId 不能为空")
    private Long orderId;

    @NotNull(message = "请选择评分")
    @Min(value = 1, message = "评分 1-5 星")
    @Max(value = 5, message = "评分 1-5 星")
    private Integer rating;

    @Size(max = 500, message = "评价内容最多 500 字")
    private String content;

    @Size(max = 9, message = "最多上传 9 张图片")
    private List<String> images;
}
