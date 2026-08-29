package com.yu.petrescue.user.dto.req;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 平台端用户角色更新请求。
 */
@Data
public class PlatformUserRoleReq {

    /**
     * 角色编码列表。
     */
    @NotNull(message = "roleCodes 不能为空")
    private List<String> roleCodes;
}
