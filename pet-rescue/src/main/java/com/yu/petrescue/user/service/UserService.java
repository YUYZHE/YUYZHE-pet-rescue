package com.yu.petrescue.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.yu.petrescue.user.dto.req.AppUserProfileUpdateReq;
import com.yu.petrescue.user.dto.resp.AppUserCenterInfoResp;
import com.yu.petrescue.user.dto.resp.AppUserProfileResp;
import com.yu.petrescue.user.entity.UserEntity;

/**
 * 用户主服务接口
 */
public interface UserService extends IService<UserEntity> {

    /**
     * 获取用户中心信息
     * @return  用户中心信息
     */
    AppUserCenterInfoResp getCenterInfo();

    /**
     * 获取当前用户画像。
     */
    AppUserProfileResp getCurrentProfile();

    /**
     * 保存当前用户画像。
     */
    AppUserProfileResp saveCurrentProfile(AppUserProfileUpdateReq req);
}
