package com.yu.petrescue.organization.dto.req;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 平台端机构入驻申请审核请求。
 */
@Data
public class PlatformOrganizationApplicationReviewReq {

    /**
     * 审核结果：1=通过，2=拒绝。
     */
    @NotNull(message = "审核状态不能为空")
    @Min(value = 1, message = "审核状态不正确")
    @Max(value = 2, message = "审核状态不正确")
    private Integer status;

    private String reviewRemark;

    /**
     * 绑定已有机构时可由平台指定目标机构。
     */
    private Long targetOrganizationId;
}
