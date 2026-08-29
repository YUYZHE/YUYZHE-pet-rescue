package com.yu.petrescue.adoption.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.adoption.entity.AdoptionApplicationEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 领养申请（当前状态） Mapper 接口
 */
@Mapper
public interface AdoptionApplicationMapper extends BaseMapper<AdoptionApplicationEntity> {
}
