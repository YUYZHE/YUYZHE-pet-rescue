package com.yu.petrescue.animal.dto.resp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * Animal card data for the mobile app.
 */
@Data
public class AppAnimalListResp {

    private Long id;

    private String name;

    private String species;

    private String breed;

    private String gender;

    private LocalDate birthDate;

    private String ageText;

    private String color;

    private BigDecimal weightKg;

    private String size;

    private String healthStatus;

    private Integer sterilized;

    private String vaccinationStatus;

    private Integer status;

    private String statusText;

    private Long organizationId;

    private String organizationName;

    private String city;

    private BigDecimal distanceKm;

    private String coverUrl;

    private LocalDateTime createdAt;
}
