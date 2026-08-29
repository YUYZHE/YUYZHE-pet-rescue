package com.yu.petrescue.user.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseIdEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色-权限关联实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_role_permission")
public class RolePermissionEntity extends BaseIdEntity {

    /**
     * 角色ID（逻辑关联 pr_role.id）
     */
    @TableField("role_id")
    private Long roleId;

    /**
     * 权限ID（逻辑关联 pr_permission.id）
     */
    @TableField("permission_id")
    private Long permissionId;

    /**
     * 授权时间
     */
    @TableField("granted_at")
    private LocalDateTime grantedAt;

}
