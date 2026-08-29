package com.yu.petrescue.organization.dto.req;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * 机构端活动分页请求。
 */
@Data
public class OrgEventPageReq {

    @NotNull(message = "请选择机构")
    @Positive(message = "机构不正确")
    private Long organizationId;

    private Integer status;

    private Integer eventType;

    private String keyword;

    @Positive(message = "pageNo must be greater than 0")
    private Long pageNo = 1L;

    @Positive(message = "pageSize must be greater than 0")
    private Long pageSize = 10L;
}
