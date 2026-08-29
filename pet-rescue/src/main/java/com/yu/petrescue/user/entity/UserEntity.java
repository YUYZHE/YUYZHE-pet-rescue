package com.yu.petrescue.user.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseSoftDeleteEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户主实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_user")
public class UserEntity extends BaseSoftDeleteEntity {

    /**
     * 登录用户名（唯一）
     */
    @TableField("username")
    private String username;

    /**
     * 密码哈希（禁止明文）
     */
    @TableField("password_hash")
    private String passwordHash;

    /**
     * 是否已设置登录密码: 0=否,1=是
     */
    @TableField("password_set")
    private Integer passwordSet;

    /**
     * 手机号（唯一，可空）
     */
    @TableField("phone")
    private String phone;

    /**
     * 手机号是否已验证: 0=否,1=是
     */
    @TableField("phone_verified")
    private Integer phoneVerified;

    /**
     * 邮箱（唯一，可空）
     */
    @TableField("email")
    private String email;

    /**
     * 邮箱是否已验证: 0=否,1=是
     */
    @TableField("email_verified")
    private Integer emailVerified;

    /**
     * 注册来源
     */
    @TableField("registered_from")
    private String registeredFrom;

    /**
     * 注册时同意的协议版本
     */
    @TableField("agreement_version")
    private String agreementVersion;

    /**
     * 0=disabled,1=active,2=locked
     */
    @TableField("status")
    private Integer status;

    /**
     * 最后登录时间
     */
    @TableField("last_login_at")
    private LocalDateTime lastLoginAt;

}
