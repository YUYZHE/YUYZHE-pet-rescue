package com.yu.petrescue.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.chat.entity.ChatMessageReadEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 消息已读回执 Mapper 接口
 */
@Mapper
public interface ChatMessageReadMapper extends BaseMapper<ChatMessageReadEntity> {
}
