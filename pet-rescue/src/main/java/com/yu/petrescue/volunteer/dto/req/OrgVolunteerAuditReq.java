package com.yu.petrescue.volunteer.dto.req;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 机构端志愿者申请审核请求。
 */
@Data
public class OrgVolunteerAuditReq {

    @NotNull(message = "请选择机构")
    @Positive(message = "机构不正确")
    private Long organizationId;

    @NotNull(message = "请选择审核结果")
    private Integer status;

    @Size(max = 200, message = "审核备注不能超过200个字符")
    private String auditNote;
}
