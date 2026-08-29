package com.yu.petrescue.adoption.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.adoption.dto.req.OrgAdoptionCheckinPageReq;
import com.yu.petrescue.adoption.dto.req.OrgAdoptionCheckinRemarkReq;
import com.yu.petrescue.adoption.dto.req.AppCommunityCheckinPageReq;
import com.yu.petrescue.adoption.dto.resp.AppCommunityCheckinResp;
import com.yu.petrescue.adoption.dto.resp.OrgAdoptionCheckinResp;
import com.yu.petrescue.adoption.dto.resp.OrgAdoptionCheckinSummaryResp;
import com.yu.petrescue.adoption.entity.AdoptionCheckinEntity;

/**
 * AdoptionCheckin 服务接口。
 */
public interface AdoptionCheckinService extends IService<AdoptionCheckinEntity> {

    /**
     * App动态页分页查询公开回访。
     */
    IPage<AppCommunityCheckinResp> appCommunityPage(AppCommunityCheckinPageReq req);

    /**
     * App动态页查询公开回访详情。
     */
    AppCommunityCheckinResp appCommunityDetail(Long checkinId);

    /**
     * 机构端分页查询回访记录。
     */
    IPage<OrgAdoptionCheckinResp> orgPage(Long operatorId, OrgAdoptionCheckinPageReq req);

    /**
     * 机构端按领养申请聚合分页查询回访。
     */
    IPage<OrgAdoptionCheckinSummaryResp> orgSummaryPage(Long operatorId, OrgAdoptionCheckinPageReq req);

    /**
     * 机构端更新回访备注。
     */
    OrgAdoptionCheckinResp orgUpdateRemark(Long operatorId, Long checkinId, OrgAdoptionCheckinRemarkReq req);
}
