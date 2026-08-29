package com.yu.petrescue.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.user.entity.PermissionEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 权限字典 Mapper 接口
 */
@Mapper
public interface PermissionMapper extends BaseMapper<PermissionEntity> {
}
