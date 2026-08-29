package com.yu.petrescue.user.dto.resp;

import lombok.Data;

/**
 * 机构端登录后的可管理机构信息。
 */
@Data
public class OrgOrganizationResp {

    private Long id;

    private String name;

    /** 机构类型（如：收容所、救助站、领养中心） */
    private String type;

    /** 省份 */
    private String province;

    /** 城市 */
    private String city;

    private Integer status;

    /**
     * 当前登录用户在该机构内的角色：owner/admin/staff。
     */
    private String roleType;

    /**
     * 当前登录用户在该机构内的角色中文名称。
     */
    private String roleTypeText;
}
