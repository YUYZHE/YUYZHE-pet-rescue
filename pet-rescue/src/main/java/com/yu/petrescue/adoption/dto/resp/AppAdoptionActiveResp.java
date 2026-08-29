package com.yu.petrescue.adoption.dto.resp;

import lombok.Data;

/**
 * Current user's active application for one animal.
 */
@Data
public class AppAdoptionActiveResp {

    private Long applicationId;

    private Long animalId;

    private Integer currentStatus;

    private String currentStatusText;

    private Boolean active;
}
