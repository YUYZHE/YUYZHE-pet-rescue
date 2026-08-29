package com.yu.petrescue.organization.dto.req;

import com.yu.petrescue.common.dto.PageQuery;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 机构端人员分页请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OrgStaffPageReq extends PageQuery {

    @NotNull(message = "organizationId不能为空")
    @Positive(message = "organizationId必须大于0")
    private Long organizationId;

    private String keyword;

    private Integer status;
}
