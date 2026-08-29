package com.yu.petrescue.donation.dto.req;

import com.yu.petrescue.common.dto.PageQuery;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 机构端捐赠项目分页请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OrgDonationCampaignPageReq extends PageQuery {

    @NotNull(message = "organizationId 不能为空")
    @Positive(message = "organizationId 必须大于0")
    private Long organizationId;

    private Integer status;

    private Integer campaignType;

    private String keyword;
}
