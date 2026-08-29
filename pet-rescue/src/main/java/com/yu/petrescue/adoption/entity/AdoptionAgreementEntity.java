package com.yu.petrescue.adoption.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseTimeEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 领养协议实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_adoption_agreement")
public class AdoptionAgreementEntity extends BaseTimeEntity {

    /**
     * 申请ID（逻辑关联 pr_adoption_application.id）
     */
    @TableField("application_id")
    private Long applicationId;

    /**
     * 0=trial,1=formal
     */
    @TableField("agreement_type")
    private Integer agreementType;

    /**
     * 协议文件URL
     */
    @TableField("file_url")
    private String fileUrl;

    /**
     * 领养人签名
     */
    @TableField("user_signature")
    private String userSignature;

    /**
     * 机构签名
     */
    @TableField("organization_signature")
    private String organizationSignature;

    /**
     * 0=draft,1=signed
     */
    @TableField("sign_status")
    private Integer signStatus;

    /**
     * 签署时间（未签署可为空）
     */
    @TableField("signed_at")
    private LocalDateTime signedAt;

}
