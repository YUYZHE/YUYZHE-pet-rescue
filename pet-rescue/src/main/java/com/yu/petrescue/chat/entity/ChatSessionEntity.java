package com.yu.petrescue.chat.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseTimeEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 聊天会话实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_chat_session")
public class ChatSessionEntity extends BaseTimeEntity {

    /**
     * 0=private,1=group
     */
    @TableField("session_type")
    private Integer sessionType;

    /**
     * 会话名称
     */
    @TableField("session_name")
    private String sessionName;

    /**
     * 业务类型: general/animal_consultation
     */
    @TableField("business_type")
    private String businessType;

    /**
     * 咨询关联动物ID（逻辑关联 pr_animal.id）
     */
    @TableField("animal_id")
    private Long animalId;

    /**
     * 咨询关联机构ID（逻辑关联 pr_organization.id）
     */
    @TableField("organization_id")
    private Long organizationId;

    /**
     * 创建人ID（逻辑关联 pr_user.id）
     */
    @TableField("created_by")
    private Long createdBy;

    /**
     * 最后一条消息ID（逻辑关联 pr_chat_message.id）
     */
    @TableField("last_message_id")
    private Long lastMessageId;

    /**
     * 最后消息摘要
     */
    @TableField("last_message_preview")
    private String lastMessagePreview;

    /**
     * 最后消息时间
     */
    @TableField("last_message_at")
    private LocalDateTime lastMessageAt;

    /**
     * 状态: 0=closed,1=active
     */
    @TableField("status")
    private Integer status;

}
