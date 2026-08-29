package com.yu.petrescue.volunteer.dto.resp;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 机构端志愿者成员响应。
 */
@Data
public class OrgVolunteerResp {

    private Long id;
    private Long userId;
    private String username;
    private String realName;
    private String phone;
    private String email;
    private String city;
    private String occupation;
    private Long organizationId;
    private String roleName;
    private Integer status;
    private String statusText;
    private Integer totalHours;
    private LocalDateTime joinedAt;
}
