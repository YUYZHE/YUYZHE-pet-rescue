package com.yu.petrescue.user.dto.req;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 平台端用户状态更新请求。
 */
@Data
public class PlatformUserStatusReq {

    /**
     * 用户状态：0=禁用，1=正常，2=锁定。
     */
    @NotNull(message = "status 不能为空")
    @Min(value = 0, message = "status 不正确")
    @Max(value = 2, message = "status 不正确")
    private Integer status;
}
