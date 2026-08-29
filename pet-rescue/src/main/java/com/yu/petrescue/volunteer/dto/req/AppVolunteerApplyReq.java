package com.yu.petrescue.volunteer.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Current user's volunteer application request.
 */
@Data
public class AppVolunteerApplyReq {

    @NotNull(message = "请选择申请机构")
    @Positive(message = "申请机构不正确")
    private Long organizationId;

    @NotBlank(message = "请填写申请理由")
    @Size(min = 5, max = 200, message = "申请理由长度需在 5 到 200 个字符之间")
    private String reason;
}
