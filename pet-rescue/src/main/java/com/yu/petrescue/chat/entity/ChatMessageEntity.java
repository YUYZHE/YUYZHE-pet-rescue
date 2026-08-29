package com.yu.petrescue.chat.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseIdEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 聊天消息实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_chat_message")
public class ChatMessageEntity extends BaseIdEntity {

    /**
     * 会话ID（逻辑关联 pr_chat_session.id）
     */
    @TableField("session_id")
    private Long sessionId;

    /**
     * 发送者ID（逻辑关联 pr_user.id）
     */
    @TableField("sender_id")
    private Long senderId;

    /**
     * 发送身份: user/org_admin
     */
    @TableField("sender_type")
    private String senderType;

    /**
     * 消息内容。文本消息必填，附件消息可作为说明文字。
     */
    @TableField("content")
    private String content;

    /**
     * text/image/file/video
     */
    @TableField("content_type")
    private String contentType;

    /**
     * 附件对象名（MinIO objectName）。
     */
    @TableField("attachment_object_name")
    private String attachmentObjectName;

    /**
     * 附件原始文件名。
     */
    @TableField("attachment_name")
    private String attachmentName;

    /**
     * 附件大小（bytes）。
     */
    @TableField("attachment_size")
    private Long attachmentSize;

    /**
     * 附件 MIME 类型。
     */
    @TableField("attachment_mime_type")
    private String attachmentMimeType;

    /**
     * 发送时间
     */
    @TableField("send_at")
    private LocalDateTime sendAt;

}
