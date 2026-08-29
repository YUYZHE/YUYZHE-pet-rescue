package com.yu.petrescue.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.chat.entity.NotificationEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统通知 Mapper 接口
 */
@Mapper
public interface NotificationMapper extends BaseMapper<NotificationEntity> {
}
