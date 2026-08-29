package com.yu.petrescue.chat.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseIdEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 消息已读回执实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_chat_message_read")
public class ChatMessageReadEntity extends BaseIdEntity {

    /**
     * 消息ID（逻辑关联 pr_chat_message.id）
     */
    @TableField("message_id")
    private Long messageId;

    /**
     * 阅读人ID（逻辑关联 pr_user.id）
     */
    @TableField("reader_id")
    private Long readerId;

    /**
     * 阅读时间
     */
    @TableField("read_at")
    private LocalDateTime readAt;

}
