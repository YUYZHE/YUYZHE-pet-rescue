package com.yu.petrescue.organization.dto.req;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 机构端活动报名处理请求。
 */
@Data
public class OrgEventParticipantAuditReq {

    @NotNull(message = "请选择机构")
    @Positive(message = "机构不正确")
    private Long organizationId;

    @NotNull(message = "请选择处理结果")
    private Integer status;

    @Size(max = 200, message = "备注不能超过200个字符")
    private String remark;
}
