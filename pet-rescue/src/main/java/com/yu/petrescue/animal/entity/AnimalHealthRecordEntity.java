package com.yu.petrescue.animal.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseTimeEntity;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 动物健康记录实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_animal_health_record")
public class AnimalHealthRecordEntity extends BaseTimeEntity {

    /**
     * 动物ID（逻辑关联 pr_animal.id）
     */
    @TableField("animal_id")
    private Long animalId;

    /**
     * 检查日期
     */
    @TableField("examination_date")
    private LocalDate examinationDate;

    /**
     * 兽医姓名
     */
    @TableField("veterinarian")
    private String veterinarian;

    /**
     * 检查时体重kg
     */
    @TableField("weight_kg")
    private BigDecimal weightKg;

    /**
     * 健康详情
     */
    @TableField("health_details")
    private String healthDetails;

    /**
     * 已接种疫苗
     */
    @TableField("vaccines_administered")
    private String vaccinesAdministered;

    /**
     * 手术信息
     */
    @TableField("surgery_details")
    private String surgeryDetails;

    /**
     * 备注
     */
    @TableField("remark")
    private String remark;

}
