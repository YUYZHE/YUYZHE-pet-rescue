package com.yu.petrescue.donation.dto.resp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 机构端捐赠项目响应。
 */
@Data
public class OrgDonationCampaignResp {

    private Long id;
    private Long organizationId;
    private String title;
    private String description;
    private String contentHtml;
    private String coverImage;
    private String coverImageObjectName;
    private Integer campaignType;
    private String campaignTypeText;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private BigDecimal targetAmount;
    private BigDecimal raisedAmount;
    private Integer status;
    private String statusText;
    private Long recordCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
