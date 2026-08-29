package com.yu.petrescue.recommendation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.recommendation.entity.UserAnimalInteractionEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * Mapper for user-animal behavior records.
 */
@Mapper
public interface UserAnimalInteractionMapper extends BaseMapper<UserAnimalInteractionEntity> {
}
