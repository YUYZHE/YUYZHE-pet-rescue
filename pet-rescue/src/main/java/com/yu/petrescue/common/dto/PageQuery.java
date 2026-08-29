package com.yu.petrescue.common.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 分页查询基类
 */
@Data
public class PageQuery {

    /**
     * 页码，从 1 开始
     */
    @Min(value = 1, message = "pageNo 不能小于 1")
    private long pageNo = 1;

    /**
     * 每页条数
     */
    @Min(value = 1, message = "pageSize 不能小于 1")
    @Max(value = 200, message = "pageSize 不能超过 200")
    private long pageSize = 10;
}
