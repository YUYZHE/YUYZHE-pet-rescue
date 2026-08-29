package com.yu.petrescue.adoption.dto.req;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * Organization-admin request for moving an adoption application to the next status.
 */
@Data
public class OrgAdoptionStatusUpdateReq {

    @NotNull
    private Long organizationId;

    @NotNull
    private Integer targetStatus;

    private String operationNote;

    private LocalDateTime trialStartAt;

    private LocalDateTime trialEndAt;

    private String trialEvaluation;

    private Integer agreementType;

    private String agreementFileUrl;

    private Integer agreementSignStatus;

    private LocalDateTime signedAt;
}
