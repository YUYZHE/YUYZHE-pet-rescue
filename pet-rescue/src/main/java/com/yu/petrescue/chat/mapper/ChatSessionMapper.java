package com.yu.petrescue.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.chat.entity.ChatSessionEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 聊天会话 Mapper 接口
 */
@Mapper
public interface ChatSessionMapper extends BaseMapper<ChatSessionEntity> {
}
