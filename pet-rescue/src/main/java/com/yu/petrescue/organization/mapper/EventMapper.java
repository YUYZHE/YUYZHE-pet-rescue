package com.yu.petrescue.organization.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.organization.entity.EventEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 公益活动 Mapper 接口
 */
@Mapper
public interface EventMapper extends BaseMapper<EventEntity> {
}
