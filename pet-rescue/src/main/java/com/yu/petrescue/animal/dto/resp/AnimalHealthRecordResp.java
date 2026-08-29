package com.yu.petrescue.animal.dto.resp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 动物健康记录响应。
 */
@Data
public class AnimalHealthRecordResp {

    private Long id;
    private Long animalId;
    private LocalDate examinationDate;
    private String veterinarian;
    private BigDecimal weightKg;
    private String healthDetails;
    private String vaccinesAdministered;
    private String surgeryDetails;
    private String remark;
    private LocalDateTime createdAt;
}
