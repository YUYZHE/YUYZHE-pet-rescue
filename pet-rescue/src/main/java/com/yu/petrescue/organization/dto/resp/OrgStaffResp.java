package com.yu.petrescue.organization.dto.resp;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 机构人员响应。
 */
@Data
public class OrgStaffResp {

    private Long id;

    private Long organizationId;

    private Long userId;

    private String username;

    private String phone;

    private String email;

    private String roleType;

    private String roleTypeText;

    private Integer status;

    private String statusText;

    private LocalDateTime assignedAt;
}
