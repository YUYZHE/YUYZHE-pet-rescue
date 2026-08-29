package com.yu.petrescue.user.dto.req;

import com.yu.petrescue.common.dto.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 平台端用户分页查询请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PlatformUserPageReq extends PageQuery {

    /**
     * 用户名、手机号或邮箱关键字。
     */
    private String keyword;

    /**
     * 用户状态：0=禁用，1=正常，2=锁定。
     */
    private Integer status;

    /**
     * 角色编码。
     */
    private String roleCode;
}
