package com.yu.petrescue.donation.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yu.petrescue.donation.dto.req.AppDonationRecordPageReq;
import com.yu.petrescue.donation.dto.resp.AppDonationRecordResp;
import com.yu.petrescue.donation.entity.DonationRecordEntity;

/**
 * 捐赠记录服务接口。
 */
public interface DonationRecordService extends IService<DonationRecordEntity> {

    /**
     * 分页查询当前用户的捐赠记录。
     */
    IPage<AppDonationRecordResp> pageCurrentUserDonations(Long userId, AppDonationRecordPageReq req);
}
