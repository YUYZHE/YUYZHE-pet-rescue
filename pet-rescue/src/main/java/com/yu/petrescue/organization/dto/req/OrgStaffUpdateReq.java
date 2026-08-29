package com.yu.petrescue.organization.dto.req;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 机构端更新人员请求。
 */
@Data
public class OrgStaffUpdateReq {

    @NotBlank(message = "人员角色不能为空")
    private String roleType;

    @Min(value = 0, message = "人员状态不正确")
    @Max(value = 1, message = "人员状态不正确")
    private Integer status;
}
