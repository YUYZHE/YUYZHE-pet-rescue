package com.yu.petrescue.user.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseIdEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户-角色关联实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_user_role")
public class UserRoleEntity extends BaseIdEntity {

    /**
     * 用户ID（逻辑关联 pr_user.id）
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 角色ID（逻辑关联 pr_role.id）
     */
    @TableField("role_id")
    private Long roleId;

    /**
     * 分配时间
     */
    @TableField("assigned_at")
    private LocalDateTime assignedAt;

}
