package com.yu.petrescue.animal.dto.req;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;
import lombok.Data;

/**
 * Mobile animal list query.
 */
@Data
public class AppAnimalPageReq {

    @Min(value = 1, message = "pageNo must be greater than 0")
    private Long pageNo = 1L;

    @Min(value = 1, message = "pageSize must be greater than 0")
    @Max(value = 50, message = "pageSize cannot exceed 50")
    private Long pageSize = 10L;

    private String species;

    private String keyword;

    private String gender;

    private String size;

    private Integer sterilized;

    private String vaccinationStatus;

    private String city;

    @Min(value = 0, message = "ageMinMonths 不能小于 0")
    private Integer ageMinMonths;

    @Min(value = 0, message = "ageMaxMonths 不能小于 0")
    private Integer ageMaxMonths;

    @DecimalMin(value = "-90.0", message = "纬度不能小于 -90")
    @DecimalMax(value = "90.0", message = "纬度不能大于 90")
    private BigDecimal latitude;

    @DecimalMin(value = "-180.0", message = "经度不能小于 -180")
    @DecimalMax(value = "180.0", message = "经度不能大于 180")
    private BigDecimal longitude;
}
