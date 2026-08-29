package com.yu.petrescue.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.user.entity.UserEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户主 Mapper 接口
 */
@Mapper
public interface UserMapper extends BaseMapper<UserEntity> {
}
