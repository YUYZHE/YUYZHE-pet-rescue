package com.yu.petrescue.organization.dto.resp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 机构端活动响应。
 */
@Data
public class OrgEventResp {

    private Long id;

    private Long organizationId;

    private String title;

    private String description;

    private String contentHtml;

    private String coverImage;

    private String coverImageObjectName;

    private String location;

    private Integer eventType;

    private String eventTypeText;

    private LocalDateTime startAt;

    private LocalDateTime endAt;

    private Integer volunteersNeeded;

    private BigDecimal donationGoal;

    private Integer status;

    private String statusText;

    private Long appliedCount;

    private Long approvedCount;

    private Long attendedCount;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
