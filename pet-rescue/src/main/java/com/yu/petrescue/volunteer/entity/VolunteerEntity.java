package com.yu.petrescue.volunteer.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseSoftDeleteEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 志愿者成员实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_volunteer")
public class VolunteerEntity extends BaseSoftDeleteEntity {

    /**
     * 用户ID（逻辑关联 pr_user.id）
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 机构ID（逻辑关联 pr_organization.id）
     */
    @TableField("organization_id")
    private Long organizationId;

    /**
     * 角色名（如宣传/护理）
     */
    @TableField("role_name")
    private String roleName;

    /**
     * 0=active,1=left
     */
    @TableField("status")
    private Integer status;

    /**
     * 累计服务时长
     */
    @TableField("total_hours")
    private Integer totalHours;

    /**
     * 加入时间
     */
    @TableField("joined_at")
    private LocalDateTime joinedAt;

}
