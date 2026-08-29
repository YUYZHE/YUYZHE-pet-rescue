package com.yu.petrescue.volunteer.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseIdEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 志愿者申请实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_volunteer_application")
public class VolunteerApplicationEntity extends BaseIdEntity {

    /**
     * 申请用户ID（逻辑关联 pr_user.id）
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 机构ID（逻辑关联 pr_organization.id）
     */
    @TableField("organization_id")
    private Long organizationId;

    /**
     * 申请理由
     */
    @TableField("reason")
    private String reason;

    /**
     * 0=pending,1=approved,2=rejected
     */
    @TableField("status")
    private Integer status;

    /**
     * 申请时间
     */
    @TableField("apply_at")
    private LocalDateTime applyAt;

    /**
     * 更新时间
     */
    @TableField("updated_at")
    private LocalDateTime updatedAt;

}
