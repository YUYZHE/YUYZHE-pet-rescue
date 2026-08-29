package com.yu.petrescue.adoption.dto.req;

import com.yu.petrescue.common.dto.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Organization-admin adoption application page query.
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OrgAdoptionPageReq extends PageQuery {

    private Long organizationId;

    private Integer status;

    private String keyword;
}
