package com.yu.petrescue.volunteer.dto.resp;

import java.math.BigDecimal;
import lombok.Data;

/**
 * Organization option shown when the current user applies to become a volunteer.
 */
@Data
public class AppVolunteerOrganizationResp {

    private Long id;

    private String name;

    private String type;

    private String city;

    private String address;

    private BigDecimal latitude;

    private BigDecimal longitude;

    private BigDecimal distanceKm;

    private String introduction;

    private Boolean canApply;

    private Integer membershipStatus;

    private Integer applicationStatus;

    private String applicationStatusText;
}
