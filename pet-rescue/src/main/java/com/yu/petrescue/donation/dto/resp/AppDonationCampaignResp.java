package com.yu.petrescue.donation.dto.resp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * App端捐赠项目响应。
 */
@Data
public class AppDonationCampaignResp {

    private Long id;
    private Long organizationId;
    private String organizationName;
    private String title;
    private String description;
    private String contentHtml;
    private String coverImage;
    private Integer campaignType;
    private String campaignTypeText;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private BigDecimal targetAmount;
    private BigDecimal raisedAmount;
    private Integer status;
    private String statusText;
    private Boolean donatable;
}
