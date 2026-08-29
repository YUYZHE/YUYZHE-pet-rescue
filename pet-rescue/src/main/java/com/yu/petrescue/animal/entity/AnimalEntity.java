package com.yu.petrescue.animal.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseSoftDeleteEntity;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 动物档案主实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_animal")
public class AnimalEntity extends BaseSoftDeleteEntity {

    /**
     * 所属机构ID（逻辑关联 pr_organization.id）
     */
    @TableField("organization_id")
    private Long organizationId;

    /**
     * 动物名称
     */
    @TableField("name")
    private String name;

    /**
     * 物种（猫/狗等）
     */
    @TableField("species")
    private String species;

    /**
     * 品种
     */
    @TableField("breed")
    private String breed;

    /**
     * 性别: M/F
     */
    @TableField("gender")
    private String gender;

    /**
     * 出生日期（或估算）
     */
    @TableField("birth_date")
    private LocalDate birthDate;

    /**
     * 毛色
     */
    @TableField("color")
    private String color;

    /**
     * 体重kg
     */
    @TableField("weight_kg")
    private BigDecimal weightKg;

    /**
     * 体型（小/中/大）
     */
    @TableField("size")
    private String size;

    /**
     * 性格类型ID（逻辑关联 pr_personality_type.id）
     */
    @TableField("personality_type_id")
    private Long personalityTypeId;

    /**
     * 健康状态
     */
    @TableField("health_status")
    private String healthStatus;

    /**
     * 是否绝育: 0=否,1=是
     */
    @TableField("sterilized")
    private Integer sterilized;

    /**
     * 疫苗状态
     */
    @TableField("vaccination_status")
    private String vaccinationStatus;

    /**
     * 宠物活跃度: 1=低,2=中,3=高
     */
    @TableField("activity_level")
    private Integer activityLevel;

    /**
     * 照护难度: 1=低,2=中,3=高
     */
    @TableField("care_difficulty")
    private Integer careDifficulty;

    /**
     * 是否适合有儿童家庭: 0=未知/否,1=是
     */
    @TableField("good_with_children")
    private Integer goodWithChildren;

    /**
     * 是否适合有老人家庭: 0=未知/否,1=是
     */
    @TableField("good_with_elderly")
    private Integer goodWithElderly;

    /**
     * 陪伴需求: 1=低,2=中,3=高
     */
    @TableField("need_company_level")
    private Integer needCompanyLevel;

    /**
     * 救助日期
     */
    @TableField("rescue_date")
    private LocalDate rescueDate;

    /**
     * 收容原因
     */
    @TableField("intake_reason")
    private String intakeReason;

    /**
     * 0=draft,1=adoptable,2=reserved,3=trial,4=adopted,5=offline
     */
    @TableField("status")
    private Integer status;

    /**
     * 详情浏览次数
     */
    @TableField("view_count")
    private Integer viewCount;

}
