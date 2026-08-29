package com.yu.petrescue.chat.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseIdEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统通知实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_notification")
public class NotificationEntity extends BaseIdEntity {

    /**
     * 接收用户ID（逻辑关联 pr_user.id）
     */
    @TableField("recipient_id")
    private Long recipientId;

    /**
     * 通知标题
     */
    @TableField("title")
    private String title;

    /**
     * 通知内容
     */
    @TableField("content")
    private String content;

    /**
     * 0=system,1=adoption,2=event,3=donation
     */
    @TableField("type")
    private Integer type;

    /**
     * 业务对象ID（逻辑关联）
     */
    @TableField("reference_id")
    private Long referenceId;

    /**
     * 0=unread,1=read
     */
    @TableField("status")
    private Integer status;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private LocalDateTime createdAt;

    /**
     * 已读时间
     */
    @TableField("read_at")
    private LocalDateTime readAt;

}
