package com.yu.petrescue.organization.dto.resp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 机构端机构资料响应。
 */
@Data
public class OrgOrganizationProfileResp {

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
