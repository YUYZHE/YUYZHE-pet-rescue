package com.yu.petrescue.organization.dto.req;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 平台端机构状态更新请求。
 */
@Data
public class PlatformOrganizationStatusReq {

    /**
     * 机构状态：0=待审核，1=启用，2=禁用。
     */
    @NotNull(message = "status 不能为空")
    @Min(value = 0, message = "status 不正确")
    @Max(value = 2, message = "status 不正确")
    private Integer status;
}
