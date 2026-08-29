package com.yu.petrescue.organization.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.organization.dto.req.AppEventJoinReq;
import com.yu.petrescue.organization.dto.req.AppEventPageReq;
import com.yu.petrescue.organization.dto.req.OrgEventPageReq;
import com.yu.petrescue.organization.dto.req.OrgEventSaveReq;
import com.yu.petrescue.organization.dto.req.OrgEventStatusReq;
import com.yu.petrescue.organization.dto.resp.AppEventResp;
import com.yu.petrescue.organization.dto.resp.OrgEventResp;
import com.yu.petrescue.organization.entity.EventEntity;

/**
 * Event 服务接口。
 */
public interface EventService extends IService<EventEntity> {

    /**
     * App端分页查询可见活动。
     */
    IPage<AppEventResp> appPage(Long userId, AppEventPageReq req);

    /**
     * App端查询活动详情。
     */
    AppEventResp appDetail(Long userId, Long eventId);

    /**
     * App端报名活动。
     */
    AppEventResp appJoin(Long userId, Long eventId, AppEventJoinReq req);

    /**
     * 机构端分页查询活动。
     */
    IPage<OrgEventResp> orgPage(Long operatorId, OrgEventPageReq req);

    /**
     * 机构端查询活动详情。
     */
    OrgEventResp orgDetail(Long operatorId, Long eventId, Long organizationId);

    /**
     * 机构端创建活动。
     */
    OrgEventResp orgCreate(Long operatorId, OrgEventSaveReq req);

    /**
     * 机构端更新活动。
     */
    OrgEventResp orgUpdate(Long operatorId, Long eventId, OrgEventSaveReq req);

    /**
     * 机构端更新活动状态。
     */
    OrgEventResp orgUpdateStatus(Long operatorId, Long eventId, OrgEventStatusReq req);
}
