package com.yu.petrescue.organization.dto.req;

import com.yu.petrescue.common.dto.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 平台端机构入驻申请分页请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PlatformOrganizationApplicationPageReq extends PageQuery {

    private String keyword;

    /**
     * 状态：0=待审核，1=已通过，2=已拒绝。
     */
    private Integer status;
}
