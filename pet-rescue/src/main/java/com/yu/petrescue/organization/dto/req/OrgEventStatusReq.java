package com.yu.petrescue.organization.dto.req;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * 机构端活动状态更新请求。
 */
@Data
public class OrgEventStatusReq {

    @NotNull(message = "请选择机构")
    @Positive(message = "机构不正确")
    private Long organizationId;

    @NotNull(message = "请选择活动状态")
    private Integer status;
}
