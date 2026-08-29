package com.yu.petrescue.organization.dto.req;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import lombok.Data;

/**
 * 机构端机构资料更新请求。
 */
@Data
public class OrgOrganizationUpdateReq {

    @NotBlank(message = "机构名称不能为空")
    private String name;

    private String type;

    private String licenseCode;

    private String contactName;

    private String contactPhone;

    private String contactEmail;

    private String province;

    private String city;

    private String address;

    private BigDecimal latitude;

    private BigDecimal longitude;

    private String introduction;
}
