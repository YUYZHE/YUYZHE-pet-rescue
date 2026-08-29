package com.yu.petrescue.donation.dto.req;

import com.yu.petrescue.common.dto.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * App端捐赠项目分页请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AppDonationCampaignPageReq extends PageQuery {

    private Integer campaignType;

    private String keyword;
}
