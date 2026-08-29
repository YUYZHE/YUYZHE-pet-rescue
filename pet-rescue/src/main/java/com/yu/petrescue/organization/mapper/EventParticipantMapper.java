package com.yu.petrescue.organization.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.organization.entity.EventParticipantEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 活动参与者关联 Mapper 接口
 */
@Mapper
public interface EventParticipantMapper extends BaseMapper<EventParticipantEntity> {
}
