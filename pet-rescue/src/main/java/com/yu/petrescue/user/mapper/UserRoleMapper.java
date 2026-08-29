package com.yu.petrescue.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.user.entity.UserRoleEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户-角色关联 Mapper 接口
 */
@Mapper
public interface UserRoleMapper extends BaseMapper<UserRoleEntity> {
}
