package com.yu.petrescue.organization.enums;

import com.yu.petrescue.common.exception.ErrorCode;

/**
 * 机构模块错误码。
 *
 * <p>编号段 5200-5299 预留给 organization 模块。</p>
 */
public interface OrganizationErrorCodeConstants {

    ErrorCode ORGANIZATION_ID_INVALID = new ErrorCode(5200, "organizationId must be greater than 0");

    ErrorCode ORGANIZATION_FORBIDDEN = new ErrorCode(5201, "无权管理该机构数据");

    ErrorCode EVENT_NOT_FOUND = new ErrorCode(5202, "活动不存在或不属于当前机构");

    ErrorCode EVENT_STATUS_INVALID = new ErrorCode(5203, "活动状态不正确");

    ErrorCode EVENT_TIME_INVALID = new ErrorCode(5204, "活动结束时间不能早于开始时间");

    ErrorCode EVENT_NOT_JOINABLE = new ErrorCode(5205, "当前活动暂不能报名");

    ErrorCode EVENT_ALREADY_JOINED = new ErrorCode(5206, "你已报名该活动，请勿重复提交");

    ErrorCode EVENT_PARTICIPANT_NOT_FOUND = new ErrorCode(5207, "活动报名记录不存在或不属于当前机构");

    ErrorCode EVENT_PARTICIPANT_STATUS_INVALID = new ErrorCode(5208, "报名处理状态不正确");

    ErrorCode EVENT_TYPE_INVALID = new ErrorCode(5209, "活动类型不正确");

    ErrorCode EVENT_VOLUNTEER_REQUIRED = new ErrorCode(5210, "报名志愿服务活动前请先成为该机构志愿者");

    ErrorCode ORGANIZATION_STAFF_ROLE_INVALID = new ErrorCode(5211, "机构人员角色不正确");

    ErrorCode ORGANIZATION_STAFF_NOT_FOUND = new ErrorCode(5212, "机构人员不存在");

    ErrorCode ORGANIZATION_STAFF_ACCOUNT_NOT_FOUND = new ErrorCode(5213, "未找到对应用户，请先让用户注册账号");

    ErrorCode ORGANIZATION_STAFF_PERMISSION_DENIED = new ErrorCode(5214, "只有机构创建人或管理员可以管理机构人员");

    ErrorCode ORGANIZATION_OWNER_REQUIRED = new ErrorCode(5215, "机构至少需要保留一个启用中的创建人");

    ErrorCode ORGANIZATION_APPLICATION_NOT_FOUND = new ErrorCode(5216, "机构入驻申请不存在");

    ErrorCode ORGANIZATION_APPLICATION_STATUS_INVALID = new ErrorCode(5217, "机构入驻申请状态不正确");

    ErrorCode ORGANIZATION_APPLICATION_TYPE_INVALID = new ErrorCode(5218, "机构入驻申请类型不正确");

    ErrorCode ORGANIZATION_APPLICATION_TARGET_REQUIRED = new ErrorCode(5219, "绑定已有机构时必须选择目标机构");
}
