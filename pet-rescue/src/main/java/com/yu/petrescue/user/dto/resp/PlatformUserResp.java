package com.yu.petrescue.user.dto.resp;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 平台端用户管理响应。
 */
@Data
public class PlatformUserResp {

    private Long id;

    private String username;

    private String phone;

    private String email;

    private String realName;

    private String avatar;

    private Integer status;

    private String statusText;

    private String registeredFrom;

    private LocalDateTime lastLoginAt;

    private LocalDateTime createdAt;

    private List<String> roleCodes;

    private List<String> roleNames;
}
