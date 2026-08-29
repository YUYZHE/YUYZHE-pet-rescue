package com.yu.petrescue.organization.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.organization.entity.OrganizationApplicationEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 机构入驻申请 Mapper。
 */
@Mapper
public interface OrganizationApplicationMapper extends BaseMapper<OrganizationApplicationEntity> {
}
