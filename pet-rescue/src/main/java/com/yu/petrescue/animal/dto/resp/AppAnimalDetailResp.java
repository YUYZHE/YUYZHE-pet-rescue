package com.yu.petrescue.animal.dto.resp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;

/**
 * Mobile animal detail data.
 */
@Data
public class AppAnimalDetailResp {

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

    private LocalDate rescueDate;

    private String intakeReason;

    private Integer status;

    private String statusText;

    private Integer viewCount;

    private LocalDateTime createdAt;

    private Long organizationId;

    private String organizationName;

    private String city;

    private String address;

    private BigDecimal latitude;

    private BigDecimal longitude;

    private String contactPhone;

    private String introduction;

    private String coverUrl;

    private List<Media> mediaList = new ArrayList<>();

    private HealthSummary latestHealthRecord;

    @Data
    public static class Media {

        private Long id;

        private String mediaType;

        private String url;

        private String description;

        private Integer isCover;
    }

    @Data
    public static class HealthSummary {

        private Long id;

        private LocalDate examinationDate;

        private BigDecimal weightKg;

        private String healthDetails;

        private String vaccinesAdministered;

        private String surgeryDetails;

        private LocalDateTime updatedAt;
    }
}
