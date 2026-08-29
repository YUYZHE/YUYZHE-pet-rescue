package com.yu.petrescue.adoption.dto.resp;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 领养协议响应对象
 */
@Data
public class AdoptionAgreementResp {

    /**
     * 协议主键
     */
    private Long id;

    /**
     * 申请ID（逻辑关联 pr_adoption_application.id）
     */
    private Long applicationId;

    /**
     * 0=trial,1=formal
     */
    private Integer agreementType;

    /**
     * 协议文件URL
     */
    private String fileUrl;

    /**
     * 领养人签名
     */
    private String userSignature;

    /**
     * 机构签名
     */
    private String organizationSignature;

    /**
     * 0=draft,1=signed
     */
    private Integer signStatus;

    /**
     * 签署时间（未签署可为空）
     */
    private LocalDateTime signedAt;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

}
