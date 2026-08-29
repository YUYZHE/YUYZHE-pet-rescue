package com.yu.petrescue.user.dto.resp;

import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 机构端登录响应。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OrgLoginResp extends AppLoginResp {

    private List<OrgOrganizationResp> organizations;

    private Long currentOrganizationId;
}
