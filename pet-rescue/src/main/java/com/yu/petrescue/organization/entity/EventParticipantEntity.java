package com.yu.petrescue.organization.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseIdEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 活动参与者关联实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_event_participant")
public class EventParticipantEntity extends BaseIdEntity {

    /**
     * 活动ID（逻辑关联 pr_event.id）
     */
    @TableField("event_id")
    private Long eventId;

    /**
     * 用户ID（逻辑关联 pr_user.id）
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 参与角色 volunteer/donor/attendee
     */
    @TableField("role_name")
    private String roleName;

    /**
     * 0=applied,1=approved,2=rejected,3=attended
     */
    @TableField("status")
    private Integer status;

    /**
     * 报名时间
     */
    @TableField("joined_at")
    private LocalDateTime joinedAt;

    /**
     * 备注
     */
    @TableField("remark")
    private String remark;

}
