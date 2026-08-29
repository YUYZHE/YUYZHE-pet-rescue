package com.yu.petrescue.organization.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.yu.petrescue.organization.dto.req.AppOrganizationApplicationCreateReq;
import com.yu.petrescue.organization.dto.req.PlatformOrganizationApplicationReviewReq;
import com.yu.petrescue.organization.entity.OrganizationApplicationEntity;

/**
 * 机构入驻申请服务。
 */
public interface OrganizationApplicationService extends IService<OrganizationApplicationEntity> {

    String TYPE_NEW_ORG = "new_org";
    String TYPE_BIND_EXISTING = "bind_existing";

    int STATUS_PENDING = 0;
    int STATUS_APPROVED = 1;
    int STATUS_REJECTED = 2;

    OrganizationApplicationEntity create(Long applicantUserId, AppOrganizationApplicationCreateReq req);

    OrganizationApplicationEntity review(Long reviewerUserId, Long applicationId,
                                         PlatformOrganizationApplicationReviewReq req);
}
