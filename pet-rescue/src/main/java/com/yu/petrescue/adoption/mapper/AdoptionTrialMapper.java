package com.yu.petrescue.adoption.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.adoption.entity.AdoptionTrialEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 试养记录 Mapper 接口
 */
@Mapper
public interface AdoptionTrialMapper extends BaseMapper<AdoptionTrialEntity> {
}
