package com.yu.petrescue.adoption.dto.req;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * App端动态页公开回访分页请求。
 */
@Data
public class AppCommunityCheckinPageReq {

    @Min(value = 1, message = "页码不能小于1")
    private Long pageNo = 1L;

    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 50, message = "每页数量不能超过50")
    private Long pageSize = 10L;
}
