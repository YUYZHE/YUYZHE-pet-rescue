package com.yu.petrescue.volunteer.enums;

import com.yu.petrescue.common.exception.ErrorCode;

/**
 * 志愿者模块错误码。
 *
 * <p>编号段 5000-5099 预留给 volunteer 模块。</p>
 */
public interface VolunteerErrorCodeConstants {

    ErrorCode VOLUNTEER_ORGANIZATION_ID_INVALID = new ErrorCode(5000, "organizationId must be greater than 0");
    ErrorCode VOLUNTEER_ORGANIZATION_FORBIDDEN = new ErrorCode(5001, "无权管理该机构志愿者");
    ErrorCode VOLUNTEER_APPLICATION_NOT_FOUND = new ErrorCode(5002, "志愿者申请不存在或不属于当前机构");
    ErrorCode VOLUNTEER_APPLICATION_ALREADY_REVIEWED = new ErrorCode(5003, "该志愿者申请已审核，不能重复处理");
    ErrorCode VOLUNTEER_AUDIT_STATUS_INVALID = new ErrorCode(5004, "审核状态不正确");
    ErrorCode VOLUNTEER_MEMBER_NOT_FOUND = new ErrorCode(5005, "志愿者成员不存在或不属于当前机构");
    ErrorCode VOLUNTEER_MEMBER_HOURS_INVALID = new ErrorCode(5006, "累计服务时长不能小于0");
}
