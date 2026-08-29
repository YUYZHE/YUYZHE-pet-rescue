package com.yu.petrescue.donation.dto.req;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * 机构端更新捐赠项目状态请求。
 */
@Data
public class OrgDonationCampaignStatusReq {

    @NotNull(message = "organizationId 不能为空")
    @Positive(message = "organizationId 必须大于0")
    private Long organizationId;

    @NotNull(message = "状态不能为空")
    private Integer status;
}
