package com.yu.petrescue.organization.dto.resp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

/**
 * 机构入驻申请响应。
 */
@Data
public class OrganizationApplicationResp {

    private Long id;

    private Long applicantUserId;

    private String applicationType;

    private Long targetOrganizationId;

    private String organizationName;

    private String organizationType;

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

    private List<String> proofFiles;

    private String reason;

    private Integer status;

    private String statusText;

    private String reviewRemark;

    private Long reviewerUserId;

    private LocalDateTime reviewedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
