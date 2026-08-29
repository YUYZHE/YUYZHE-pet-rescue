package com.yu.petrescue.adoption.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.adoption.entity.AdoptionHistoryEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 领养状态流转历史 Mapper 接口
 */
@Mapper
public interface AdoptionHistoryMapper extends BaseMapper<AdoptionHistoryEntity> {
}
