package com.yu.petrescue.user.dto.req;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 平台端刷新令牌请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PlatformRefreshTokenReq extends AppRefreshTokenReq {
}
