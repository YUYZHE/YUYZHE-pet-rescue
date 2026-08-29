package com.yu.petrescue.volunteer.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.volunteer.entity.VolunteerEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 志愿者成员 Mapper 接口
 */
@Mapper
public interface VolunteerMapper extends BaseMapper<VolunteerEntity> {
}
