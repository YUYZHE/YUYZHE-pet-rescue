package com.yu.petrescue.adoption.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseIdEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 领养状态流转历史实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_adoption_history")
public class AdoptionHistoryEntity extends BaseIdEntity {

    /**
     * 申请ID（逻辑关联 pr_adoption_application.id）
     */
    @TableField("application_id")
    private Long applicationId;

    /**
     * 原状态
     */
    @TableField("from_status")
    private Integer fromStatus;

    /**
     * 新状态
     */
    @TableField("to_status")
    private Integer toStatus;

    /**
     * 操作人ID（逻辑关联 pr_user.id）
     */
    @TableField("operator_id")
    private Long operatorId;

    /**
     * 操作备注
     */
    @TableField("operation_note")
    private String operationNote;

    /**
     * 操作时间
     */
    @TableField("operation_at")
    private LocalDateTime operationAt;

}
