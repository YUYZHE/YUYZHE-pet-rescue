package com.yu.petrescue.user.dto.req;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 平台端退出登录请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PlatformLogoutReq extends AppLogoutReq {
}
