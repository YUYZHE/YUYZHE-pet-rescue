package com.yu.petrescue.adoption.dto.resp;

import lombok.Data;

/**
 * Mobile adoption application result.
 */
@Data
public class AppAdoptionApplyResp {

    private Long applicationId;

    private Long animalId;

    private Integer currentStatus;

    private String currentStatusText;

    private Boolean duplicated;
}
