package com.yu.petrescue.animal.dto.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 机构端动物新增/编辑请求。
 * <p>
 * id 为空时视为新增，非空时更新对应记录。
 * </p>
 */
@Data
public class OrgAnimalSaveReq {

    /** 编辑时传入，新增时不传 */
    private Long id;

    @NotBlank(message = "动物名称不能为空")
    private String name;

    @NotBlank(message = "物种不能为空")
    private String species;

    private String breed;

    private String gender;

    private String size;

    private LocalDate birthDate;

    private String color;

    private BigDecimal weightKg;

    private LocalDate rescueDate;

    /** 封面图 MinIO objectName（前端上传后回传） */
    private String coverObjectName;

    /**
     * 目标状态。
     * <p>快速新增时传入 0（草稿）或 1（发布），编辑时按需传入。</p>
     */
    private Integer status;

    // ===== 健康与特征 =====

    private String healthStatus;

    /** 是否绝育: 0=否,1=是 */
    private Integer sterilized;

    private String vaccinationStatus;

    private String intakeReason;

    // ===== 行为特征 =====

    /** 活跃度: 1=低,2=中,3=高 */
    private Integer activityLevel;

    /** 照护难度: 1=低,2=中,3=高 */
    private Integer careDifficulty;

    /** 是否适合有儿童家庭: 0=否,1=是 */
    private Integer goodWithChildren;

    /** 是否适合有老人家庭: 0=否,1=是 */
    private Integer goodWithElderly;

    /** 陪伴需求: 1=低,2=中,3=高 */
    private Integer needCompanyLevel;
}
