package com.yu.petrescue.organization.dto.resp;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * Event participation item shown in the mobile user center.
 */
@Data
public class AppEventParticipantResp {

    private Long id;

    private Long eventId;

    private String title;

    private String location;

    private Integer eventType;

    private String eventTypeText;

    private String roleName;

    private Integer participantStatus;

    private String participantStatusText;

    private Integer eventStatus;

    private LocalDateTime startAt;

    private LocalDateTime endAt;

    private LocalDateTime joinedAt;
}
