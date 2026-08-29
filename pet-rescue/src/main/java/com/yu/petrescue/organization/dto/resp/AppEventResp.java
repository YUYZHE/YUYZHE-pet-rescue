package com.yu.petrescue.organization.dto.resp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * App端公益活动列表响应。
 */
@Data
public class AppEventResp {

    private Long id;

    private Long organizationId;

    private String organizationName;

    private String title;

    private String description;

    private String contentHtml;

    private String coverImage;

    private String location;

    private Integer eventType;

    private String eventTypeText;

    private LocalDateTime startAt;

    private LocalDateTime endAt;

    private Integer volunteersNeeded;

    private BigDecimal donationGoal;

    private Integer status;

    private String statusText;

    private Long participantCount;

    private Boolean joined;

    private Integer participantStatus;

    private String participantStatusText;

    private Boolean canJoin;

    private String joinTip;
}
