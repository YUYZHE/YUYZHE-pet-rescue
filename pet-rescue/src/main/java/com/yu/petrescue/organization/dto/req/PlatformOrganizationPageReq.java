package com.yu.petrescue.organization.dto.req;

import com.yu.petrescue.common.dto.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 平台端机构分页查询请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PlatformOrganizationPageReq extends PageQuery {

    /**
     * 机构名称、联系人、联系电话、城市关键字。
     */
    private String keyword;

    /**
     * 机构状态：0=待审核，1=启用，2=禁用。
     */
    private Integer status;
}
