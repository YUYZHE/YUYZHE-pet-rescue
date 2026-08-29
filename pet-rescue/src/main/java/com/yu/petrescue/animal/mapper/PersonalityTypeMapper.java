package com.yu.petrescue.animal.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.animal.entity.PersonalityTypeEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 宠物性格类型字典 Mapper 接口
 */
@Mapper
public interface PersonalityTypeMapper extends BaseMapper<PersonalityTypeEntity> {
}
