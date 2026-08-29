package com.yu.petrescue.organization.dto.resp;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 平台端机构管理响应。
 */
@Data
public class PlatformOrganizationResp {

    private Long id;

    private String name;

    private String type;

    private String licenseCode;

    private String contactName;

    private String contactPhone;

    private String contactEmail;

    private String province;

    private String city;

    private String address;

    private BigDecimal latitude;

    private BigDecimal longitude;

    private String introduction;

    private Integer status;

    private String statusText;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
