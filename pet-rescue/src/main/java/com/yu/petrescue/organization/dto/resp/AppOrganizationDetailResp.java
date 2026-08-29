package com.yu.petrescue.organization.dto.resp;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 用户端机构详情响应。
 */
@Data
public class AppOrganizationDetailResp {

    private Long id;

    private String name;

    private String type;

    private String contactName;

    private String contactPhone;

    private String contactEmail;

    private String province;

    private String city;

    private String address;

    private BigDecimal latitude;

    private BigDecimal longitude;

    private String introduction;

    private Long adoptableAnimalCount;
}
