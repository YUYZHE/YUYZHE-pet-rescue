package com.yu.petrescue.user.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseSoftDeleteEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色字典实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_role")
public class RoleEntity extends BaseSoftDeleteEntity {

    /**
     * 角色编码（唯一）
     */
    @TableField("code")
    private String code;

    /**
     * 角色名称
     */
    @TableField("name")
    private String name;

    /**
     * 角色描述
     */
    @TableField("description")
    private String description;

}
