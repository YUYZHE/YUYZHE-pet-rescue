package com.yu.petrescue.organization.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseTimeEntity;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 机构入驻申请实体。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_organization_application")
public class OrganizationApplicationEntity extends BaseTimeEntity {

    @TableField("applicant_user_id")
    private Long applicantUserId;

    @TableField("application_type")
    private String applicationType;

    @TableField("target_organization_id")
    private Long targetOrganizationId;

    @TableField("organization_name")
    private String organizationName;

    @TableField("organization_type")
    private String organizationType;

    @TableField("license_code")
    private String licenseCode;

    @TableField("contact_name")
    private String contactName;

    @TableField("contact_phone")
    private String contactPhone;

    @TableField("contact_email")
    private String contactEmail;

    @TableField("province")
    private String province;

    @TableField("city")
    private String city;

    @TableField("address")
    private String address;

    @TableField("latitude")
    private BigDecimal latitude;

    @TableField("longitude")
    private BigDecimal longitude;

    @TableField("introduction")
    private String introduction;

    @TableField("proof_files")
    private String proofFiles;

    @TableField("reason")
    private String reason;

    @TableField("status")
    private Integer status;

    @TableField("review_remark")
    private String reviewRemark;

    @TableField("reviewer_user_id")
    private Long reviewerUserId;

    @TableField("reviewed_at")
    private LocalDateTime reviewedAt;
}
