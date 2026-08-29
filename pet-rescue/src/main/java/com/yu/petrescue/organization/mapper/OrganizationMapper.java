package com.yu.petrescue.organization.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 救助机构信息 Mapper 接口
 */
@Mapper
public interface OrganizationMapper extends BaseMapper<OrganizationEntity> {
}
