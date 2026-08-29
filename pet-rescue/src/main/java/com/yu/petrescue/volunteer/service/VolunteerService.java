package com.yu.petrescue.volunteer.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.volunteer.dto.req.AppVolunteerApplyReq;
import com.yu.petrescue.volunteer.dto.req.AppVolunteerOrganizationQueryReq;
import com.yu.petrescue.volunteer.dto.req.OrgVolunteerApplicationPageReq;
import com.yu.petrescue.volunteer.dto.req.OrgVolunteerAuditReq;
import com.yu.petrescue.volunteer.dto.req.OrgVolunteerPageReq;
import com.yu.petrescue.volunteer.dto.req.OrgVolunteerUpdateReq;
import com.yu.petrescue.volunteer.dto.resp.AppVolunteerCenterResp;
import com.yu.petrescue.volunteer.dto.resp.AppVolunteerOrganizationResp;
import com.yu.petrescue.volunteer.dto.resp.OrgVolunteerApplicationResp;
import com.yu.petrescue.volunteer.dto.resp.OrgVolunteerResp;
import com.yu.petrescue.volunteer.entity.VolunteerEntity;
import java.util.List;

/**
 * 志愿者成员服务接口。
 */
public interface VolunteerService extends IService<VolunteerEntity> {

    /**
     * 获取当前用户的志愿者中心数据。
     */
    AppVolunteerCenterResp getCenterData(Long userId);

    /**
     * 获取当前用户可申请的救助机构列表。
     */
    List<AppVolunteerOrganizationResp> getOrganizations(Long userId, AppVolunteerOrganizationQueryReq req);

    /**
     * 提交当前用户的志愿者申请。
     */
    Long apply(Long userId, AppVolunteerApplyReq req);

    /**
     * 机构端分页查询志愿者申请。
     */
    IPage<OrgVolunteerApplicationResp> orgApplicationPage(Long operatorId, OrgVolunteerApplicationPageReq req);

    /**
     * 机构端审核志愿者申请。
     */
    OrgVolunteerApplicationResp orgAuditApplication(Long operatorId, Long applicationId, OrgVolunteerAuditReq req);

    /**
     * 机构端分页查询志愿者成员。
     */
    IPage<OrgVolunteerResp> orgMemberPage(Long operatorId, OrgVolunteerPageReq req);

    /**
     * 机构端更新志愿者成员信息。
     */
    OrgVolunteerResp orgUpdateMember(Long operatorId, Long memberId, OrgVolunteerUpdateReq req);
}
