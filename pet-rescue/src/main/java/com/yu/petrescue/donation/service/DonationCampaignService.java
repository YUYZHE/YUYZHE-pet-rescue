package com.yu.petrescue.donation.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.donation.dto.req.AppDonationCampaignPageReq;
import com.yu.petrescue.donation.dto.req.AppDonationCreateReq;
import com.yu.petrescue.donation.dto.req.OrgDonationCampaignPageReq;
import com.yu.petrescue.donation.dto.req.OrgDonationCampaignSaveReq;
import com.yu.petrescue.donation.dto.req.OrgDonationCampaignStatusReq;
import com.yu.petrescue.donation.dto.req.OrgDonationRecordPageReq;
import com.yu.petrescue.donation.dto.resp.AppDonationCampaignResp;
import com.yu.petrescue.donation.dto.resp.AppDonationRecordResp;
import com.yu.petrescue.donation.dto.resp.OrgDonationCampaignResp;
import com.yu.petrescue.donation.dto.resp.OrgDonationRecordResp;
import com.yu.petrescue.donation.entity.DonationCampaignEntity;

/**
 * DonationCampaign 服务接口。
 */
public interface DonationCampaignService extends IService<DonationCampaignEntity> {

    IPage<AppDonationCampaignResp> appPage(Long userId, AppDonationCampaignPageReq req);

    AppDonationCampaignResp appDetail(Long userId, Long campaignId);

    AppDonationRecordResp appDonate(Long userId, Long campaignId, AppDonationCreateReq req);

    IPage<OrgDonationCampaignResp> orgPage(Long operatorId, OrgDonationCampaignPageReq req);

    OrgDonationCampaignResp orgDetail(Long operatorId, Long campaignId, Long organizationId);

    OrgDonationCampaignResp orgCreate(Long operatorId, OrgDonationCampaignSaveReq req);

    OrgDonationCampaignResp orgUpdate(Long operatorId, Long campaignId, OrgDonationCampaignSaveReq req);

    OrgDonationCampaignResp orgUpdateStatus(Long operatorId, Long campaignId, OrgDonationCampaignStatusReq req);

    IPage<OrgDonationRecordResp> orgRecordPage(Long operatorId, Long campaignId, OrgDonationRecordPageReq req);
}
