package com.yu.petrescue.chat.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseIdEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 聊天参与者实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_chat_participant")
public class ChatParticipantEntity extends BaseIdEntity {

    /**
     * 会话ID（逻辑关联 pr_chat_session.id）
     */
    @TableField("session_id")
    private Long sessionId;

    /**
     * 用户ID（逻辑关联 pr_user.id）
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 加入时间
     */
    @TableField("join_at")
    private LocalDateTime joinAt;

    /**
     * 最后已读时间
     */
    @TableField("last_read_at")
    private LocalDateTime lastReadAt;

}
