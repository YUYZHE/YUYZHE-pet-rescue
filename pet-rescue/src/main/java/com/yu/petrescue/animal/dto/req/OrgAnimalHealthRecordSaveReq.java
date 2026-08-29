package com.yu.petrescue.animal.dto.req;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 机构端动物健康记录新增/编辑请求。
 */
@Data
public class OrgAnimalHealthRecordSaveReq {

    /** 编辑时传入，新增时不传 */
    private Long id;

    @NotNull(message = "检查日期不能为空")
    private LocalDate examinationDate;

    private String veterinarian;

    private BigDecimal weightKg;

    private String healthDetails;

    private String vaccinesAdministered;

    private String surgeryDetails;

    private String remark;
}
