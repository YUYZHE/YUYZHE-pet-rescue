package com.yu.petrescue.animal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.animal.entity.AnimalHealthRecordEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 动物健康记录 Mapper 接口
 */
@Mapper
public interface AnimalHealthRecordMapper extends BaseMapper<AnimalHealthRecordEntity> {
}
