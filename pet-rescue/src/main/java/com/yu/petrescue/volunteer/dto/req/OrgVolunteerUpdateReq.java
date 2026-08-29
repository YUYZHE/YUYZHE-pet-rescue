package com.yu.petrescue.volunteer.dto.req;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 机构端志愿者成员更新请求。
 */
@Data
public class OrgVolunteerUpdateReq {

    @NotNull(message = "请选择机构")
    @Positive(message = "机构不正确")
    private Long organizationId;

    @Size(max = 30, message = "角色名称不能超过30个字符")
    private String roleName;

    @Min(value = 0, message = "累计服务时长不能小于0")
    private Integer totalHours;

    private Integer status;
}
