package com.yu.petrescue.chat.dto.req;

import com.yu.petrescue.common.dto.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * App端聊天会话分页请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AppChatSessionPageReq extends PageQuery {
}
