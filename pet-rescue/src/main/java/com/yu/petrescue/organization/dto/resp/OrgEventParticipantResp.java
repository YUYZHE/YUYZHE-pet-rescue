package com.yu.petrescue.organization.dto.resp;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 机构端活动报名响应。
 */
@Data
public class OrgEventParticipantResp {

    private Long id;

    private Long eventId;

    private String eventTitle;

    private Long userId;

    private String username;

    private String phone;

    private String roleName;

    private Integer status;

    private String statusText;

    private LocalDateTime joinedAt;

    private String remark;
}
