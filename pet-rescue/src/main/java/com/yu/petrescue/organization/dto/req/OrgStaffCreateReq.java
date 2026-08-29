package com.yu.petrescue.organization.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * 机构端新增人员请求。
 */
@Data
public class OrgStaffCreateReq {

    @NotNull(message = "organizationId不能为空")
    @Positive(message = "organizationId必须大于0")
    private Long organizationId;

    @NotBlank(message = "账号类型不能为空")
    private String accountType;

    @NotBlank(message = "账号不能为空")
    private String account;

    private String countryCode = "+86";

    @NotBlank(message = "人员角色不能为空")
    private String roleType;
}
