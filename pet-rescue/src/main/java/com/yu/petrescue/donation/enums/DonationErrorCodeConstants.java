package com.yu.petrescue.donation.enums;

import com.yu.petrescue.common.exception.ErrorCode;

/**
 * 捐赠模块错误码。
 *
 * <p>编号段 5300-5399 预留给 donation 模块。</p>
 */
public interface DonationErrorCodeConstants {

    ErrorCode DONATION_CAMPAIGN_NOT_FOUND = new ErrorCode(5300, "捐赠项目不存在或不属于当前机构");
    ErrorCode DONATION_CAMPAIGN_NOT_DONATABLE = new ErrorCode(5301, "当前捐赠项目暂不能捐赠");
    ErrorCode DONATION_AMOUNT_INVALID = new ErrorCode(5302, "捐赠金额必须大于0");
    ErrorCode DONATION_STATUS_INVALID = new ErrorCode(5303, "捐赠项目状态不正确");
    ErrorCode DONATION_TYPE_INVALID = new ErrorCode(5304, "捐赠项目类型不正确");
    ErrorCode DONATION_ORGANIZATION_ID_INVALID = new ErrorCode(5305, "organizationId must be greater than 0");
    ErrorCode DONATION_ORGANIZATION_FORBIDDEN = new ErrorCode(5306, "无权管理该机构捐赠项目");
}
