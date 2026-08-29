package com.yu.petrescue.volunteer.dto.resp;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 机构端志愿者申请响应。
 */
@Data
public class OrgVolunteerApplicationResp {

    private Long id;
    private Long userId;
    private String username;
    private String realName;
    private String phone;
    private String email;
    private String city;
    private String occupation;
    private Long organizationId;
    private String reason;
    private Integer status;
    private String statusText;
    private LocalDateTime applyAt;
    private LocalDateTime updatedAt;
}
