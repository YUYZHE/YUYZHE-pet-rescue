package com.yu.petrescue.volunteer.dto.req;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.Data;

/**
 * App端志愿者机构查询条件。
 */
@Data
public class AppVolunteerOrganizationQueryReq {

    /**
     * 用户本次选择的城市，不写入用户画像。
     */
    @Size(max = 50)
    private String city;

    /**
     * 用户本次定位纬度。
     */
    @DecimalMin(value = "-90.0", message = "纬度不能小于 -90")
    @DecimalMax(value = "90.0", message = "纬度不能大于 90")
    private BigDecimal latitude;

    /**
     * 用户本次定位经度。
     */
    @DecimalMin(value = "-180.0", message = "经度不能小于 -180")
    @DecimalMax(value = "180.0", message = "经度不能大于 180")
    private BigDecimal longitude;
}
