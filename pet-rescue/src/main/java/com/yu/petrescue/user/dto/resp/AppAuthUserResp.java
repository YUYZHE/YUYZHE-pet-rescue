package com.yu.petrescue.user.dto.resp;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AppAuthUserResp {

    private Long id;

    private String username;

    private String phone;

    private Integer phoneVerified;

    private String email;

    private Integer emailVerified;

    private Integer passwordSet;

    private Integer status;

    private String registeredFrom;

    private String agreementVersion;

    private LocalDateTime lastLoginAt;

    private LocalDateTime createdAt;

    private Boolean profileCompleted;

    private Boolean newUser;
}
