package com.yu.petrescue.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.user.entity.UserProfileEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户画像扩展信息 Mapper 接口
 */
@Mapper
public interface UserProfileMapper extends BaseMapper<UserProfileEntity> {
}
