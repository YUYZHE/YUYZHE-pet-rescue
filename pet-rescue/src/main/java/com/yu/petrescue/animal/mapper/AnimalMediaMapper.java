package com.yu.petrescue.animal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.animal.entity.AnimalMediaEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 动物图片和视频 Mapper 接口
 */
@Mapper
public interface AnimalMediaMapper extends BaseMapper<AnimalMediaEntity> {
}
