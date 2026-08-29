package com.yu.petrescue.adoption.dto.req;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 领养协议创建请求
 */
@Data
public class AdoptionAgreementCreateReq {

    /**
     * 申请ID（逻辑关联 pr_adoption_application.id）
     */
    @NotNull
    private Long applicationId;

    /**
     * 0=trial,1=formal
     */
    @NotNull
    private Integer agreementType;

    /**
     * 协议文件URL
     */
    @NotNull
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
    @NotNull
    private Integer signStatus;

    /**
     * 签署时间（未签署可为空）
     */
    private LocalDateTime signedAt;

}
