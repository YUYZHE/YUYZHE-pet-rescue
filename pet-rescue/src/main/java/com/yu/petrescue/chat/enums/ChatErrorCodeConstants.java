package com.yu.petrescue.chat.enums;

import com.yu.petrescue.common.exception.ErrorCode;

/**
 * 聊天模块错误码。
 *
 * <p>编号段 4000-4099 预留给 chat 模块。</p>
 */
public interface ChatErrorCodeConstants {

    ErrorCode CHAT_ANIMAL_NOT_CONSULTABLE = new ErrorCode(4000, "宠物不存在或暂不可咨询");
    ErrorCode CHAT_ORGANIZATION_NOT_CONSULTABLE = new ErrorCode(4001, "宠物所属机构暂不可咨询");
    ErrorCode CHAT_ORGANIZATION_RECEPTIONIST_MISSING = new ErrorCode(4002, "该机构暂未配置在线接待账号，请先通过联系电话咨询");
    ErrorCode CHAT_SESSION_NOT_FOUND = new ErrorCode(4003, "会话不存在或已关闭");
    ErrorCode CHAT_SESSION_CLOSED = new ErrorCode(4004, "会话已关闭，不能继续发送消息");
    ErrorCode CHAT_CONTENT_TYPE_UNSUPPORTED = new ErrorCode(4005, "不支持的消息类型");
    ErrorCode CHAT_CONTENT_EMPTY = new ErrorCode(4006, "消息内容不能为空");
    ErrorCode CHAT_ADOPTION_APPLICATION_MISMATCH = new ErrorCode(4007, "领养申请不存在或与当前会话信息不匹配");
    ErrorCode CHAT_APPLICANT_NOT_FOUND = new ErrorCode(4008, "申请人不存在");
    ErrorCode CHAT_ANIMAL_NOT_IN_ORGANIZATION = new ErrorCode(4009, "宠物不存在或不属于当前机构");
    ErrorCode CHAT_ORGANIZATION_ID_INVALID = new ErrorCode(4010, "organizationId must be greater than 0");
    ErrorCode CHAT_SESSION_NOT_IN_ORGANIZATION = new ErrorCode(4011, "会话不存在或不属于当前机构");
    ErrorCode CHAT_ORGANIZATION_FORBIDDEN = new ErrorCode(4012, "无权管理该机构会话");
    ErrorCode CHAT_SESSION_ACCESS_DENIED = new ErrorCode(4013, "无权访问该会话");
    ErrorCode CHAT_WEBSOCKET_AUTHORIZATION_MISSING = new ErrorCode(4014, "WebSocket连接缺少Authorization");
    ErrorCode CHAT_WEBSOCKET_TOKEN_INVALID = new ErrorCode(4015, "WebSocket登录态无效");
    ErrorCode CHAT_WEBSOCKET_UNAUTHORIZED = new ErrorCode(4016, "WebSocket未登录");
    ErrorCode CHAT_ATTACHMENT_REQUIRED = new ErrorCode(4017, "附件消息缺少文件信息");
    ErrorCode CHAT_ATTACHMENT_MODULE_INVALID = new ErrorCode(4018, "附件文件类型与消息类型不匹配");
}
