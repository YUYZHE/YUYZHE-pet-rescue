package com.yu.petrescue.adoption.enums;

import com.yu.petrescue.common.exception.ErrorCode;

/**
 * 领养模块错误码。
 *
 * <p>编号段 5100-5199 预留给 adoption 模块。</p>
 */
public interface AdoptionErrorCodeConstants {

    ErrorCode ADOPTION_ORGANIZATION_ID_INVALID = new ErrorCode(5100, "organizationId must be greater than 0");

    ErrorCode ADOPTION_ORGANIZATION_FORBIDDEN = new ErrorCode(5101, "无权管理该机构领养数据");

    ErrorCode ADOPTION_CHECKIN_NOT_FOUND = new ErrorCode(5102, "回访记录不存在或不属于当前机构");
}
