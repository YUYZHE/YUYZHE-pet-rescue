package com.yu.petrescue.user.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseSoftDeleteEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 权限字典实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_permission")
public class PermissionEntity extends BaseSoftDeleteEntity {

    /**
     * 权限编码（唯一）
     */
    @TableField("code")
    private String code;

    /**
     * 权限名称
     */
    @TableField("name")
    private String name;

    /**
     * 权限描述
     */
    @TableField("description")
    private String description;

}
