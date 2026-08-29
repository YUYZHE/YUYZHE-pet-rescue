package com.yu.petrescue.adoption.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseTimeEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 试养记录实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_adoption_trial")
public class AdoptionTrialEntity extends BaseTimeEntity {

    /**
     * 申请ID（逻辑关联 pr_adoption_application.id）
     */
    @TableField("application_id")
    private Long applicationId;

    /**
     * 试养开始时间
     */
    @TableField("start_at")
    private LocalDateTime startAt;

    /**
     * 试养结束时间
     */
    @TableField("end_at")
    private LocalDateTime endAt;

    /**
     * 0=ongoing,1=completed,2=terminated
     */
    @TableField("status")
    private Integer status;

    /**
     * 管理员评价
     */
    @TableField("evaluation")
    private String evaluation;

}
