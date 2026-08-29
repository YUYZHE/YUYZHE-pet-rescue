package com.yu.petrescue.adoption.dto.req;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 机构端回访备注请求。
 */
@Data
public class OrgAdoptionCheckinRemarkReq {

    @NotNull(message = "请选择机构")
    @Positive(message = "机构不正确")
    private Long organizationId;

    @Size(max = 200, message = "备注不能超过200个字符")
    private String remark;
}
