package com.yu.petrescue.adoption.dto.resp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * Adoption workflow item shown in the mobile user center.
 */
@Data
public class AppAdoptionRecordResp {

    private Long applicationId;

    private Long userId;

    private String applicantName;

    private String applicantPhone;

    private Long animalId;

    private String animalName;

    private String animalCoverUrl;

    private String animalSize;

    private String animalGender;

    private Integer animalSterilized;

    private Long organizationId;

    private String organizationName;

    private BigDecimal matchScore;

    private Integer currentStatus;

    private String currentStatusText;

    private String applyNote;

    private LocalDateTime applyAt;

    private LocalDateTime updatedAt;

    private Long trialId;

    private Integer trialStatus;

    private LocalDateTime trialStartAt;

    private LocalDateTime trialEndAt;

    private Long agreementId;

    private Integer agreementSignStatus;

    private LocalDateTime signedAt;

    private Integer checkinCount;
}
