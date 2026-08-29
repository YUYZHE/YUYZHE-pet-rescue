package com.yu.petrescue.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.chat.entity.ChatParticipantEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 聊天参与者 Mapper 接口
 */
@Mapper
public interface ChatParticipantMapper extends BaseMapper<ChatParticipantEntity> {
}
