package com.yu.petrescue.animal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.animal.entity.AnimalEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 动物档案主 Mapper 接口
 */
@Mapper
public interface AnimalMapper extends BaseMapper<AnimalEntity> {
}
