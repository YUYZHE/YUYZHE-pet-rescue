package com.yu.petrescue.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.user.entity.RoleEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 角色字典 Mapper 接口
 */
@Mapper
public interface RoleMapper extends BaseMapper<RoleEntity> {
}
