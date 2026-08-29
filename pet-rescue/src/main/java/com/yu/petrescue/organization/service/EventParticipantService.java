package com.yu.petrescue.organization.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yu.petrescue.organization.dto.req.AppEventParticipantPageReq;
import com.yu.petrescue.organization.dto.req.OrgEventParticipantAuditReq;
import com.yu.petrescue.organization.dto.req.OrgEventParticipantPageReq;
import com.yu.petrescue.organization.dto.resp.AppEventParticipantResp;
import com.yu.petrescue.organization.dto.resp.OrgEventParticipantResp;
import com.yu.petrescue.organization.entity.EventParticipantEntity;

/**
 * 活动参与记录服务接口。
 */
public interface EventParticipantService extends IService<EventParticipantEntity> {

    /**
     * 分页查询当前用户参与过的活动记录。
     */
    IPage<AppEventParticipantResp> pageCurrentUserEvents(Long userId, AppEventParticipantPageReq req);

    /**
     * 机构端分页查询活动报名记录。
     */
    IPage<OrgEventParticipantResp> orgPage(Long operatorId, Long eventId, OrgEventParticipantPageReq req);

    /**
     * 机构端处理活动报名记录。
     */
    OrgEventParticipantResp orgAudit(Long operatorId, Long eventId, Long participantId, OrgEventParticipantAuditReq req);
}
