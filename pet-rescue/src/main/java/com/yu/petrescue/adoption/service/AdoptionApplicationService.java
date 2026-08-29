package com.yu.petrescue.adoption.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yu.petrescue.adoption.dto.req.AppAdoptionAgreementSignReq;
import com.yu.petrescue.adoption.dto.req.AppAdoptionApplyReq;
import com.yu.petrescue.adoption.dto.req.AppAdoptionCheckinReq;
import com.yu.petrescue.adoption.dto.req.AppAdoptionRecordPageReq;
import com.yu.petrescue.adoption.dto.req.OrgAdoptionPageReq;
import com.yu.petrescue.adoption.dto.req.OrgAdoptionStatusUpdateReq;
import com.yu.petrescue.adoption.dto.resp.AppAdoptionActiveResp;
import com.yu.petrescue.adoption.dto.resp.AppAdoptionApplyResp;
import com.yu.petrescue.adoption.dto.resp.AppAdoptionDetailResp;
import com.yu.petrescue.adoption.dto.resp.AppAdoptionRecordResp;
import com.yu.petrescue.adoption.dto.resp.OrgAdoptionDetailResp;
import com.yu.petrescue.adoption.dto.resp.OrgAdoptionRecordResp;
import com.yu.petrescue.adoption.entity.AdoptionApplicationEntity;

/**
 * 领养申请统一服务接口。
 */
public interface AdoptionApplicationService extends IService<AdoptionApplicationEntity> {

    // ==================== 用户端业务方法 ====================

    AppAdoptionApplyResp apply(Long userId, AppAdoptionApplyReq req);

    IPage<AppAdoptionRecordResp> page(Long userId, AppAdoptionRecordPageReq req);

    AppAdoptionActiveResp activeByAnimal(Long userId, Long animalId);

    AppAdoptionDetailResp detail(Long userId, Long applicationId);

    AppAdoptionDetailResp cancel(Long userId, Long applicationId);

    AppAdoptionDetailResp createCheckin(Long userId, Long applicationId, AppAdoptionCheckinReq req);

    AppAdoptionDetailResp signAgreement(Long userId, Long applicationId, AppAdoptionAgreementSignReq req);

    // ==================== 机构端业务方法 ====================

    IPage<OrgAdoptionRecordResp> orgPage(Long operatorId, OrgAdoptionPageReq req);

    OrgAdoptionDetailResp orgDetail(Long operatorId, Long organizationId, Long applicationId);

    OrgAdoptionDetailResp orgUpdateStatus(Long operatorId, Long applicationId, OrgAdoptionStatusUpdateReq req);
}
