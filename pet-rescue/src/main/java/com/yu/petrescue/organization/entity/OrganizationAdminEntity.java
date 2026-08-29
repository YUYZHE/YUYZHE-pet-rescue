package com.yu.petrescue.organization.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseIdEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Organization administrator assignment.
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_organization_admin")
public class OrganizationAdminEntity extends BaseIdEntity {

    @TableField("organization_id")
    private Long organizationId;

    @TableField("user_id")
    private Long userId;

    /**
     * 人员角色：owner=机构创建人，admin=机构管理员，staff=普通员工
     */
    @TableField("role_type")
    private String roleType;

    @TableField("status")
    private Integer status;

    @TableField("assigned_at")
    private LocalDateTime assignedAt;
}
