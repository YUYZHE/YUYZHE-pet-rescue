package com.yu.petrescue.volunteer.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.volunteer.entity.VolunteerApplicationEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 志愿者申请 Mapper 接口
 */
@Mapper
public interface VolunteerApplicationMapper extends BaseMapper<VolunteerApplicationEntity> {
}
