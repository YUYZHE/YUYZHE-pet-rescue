package com.yu.petrescue.organization.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import lombok.Data;

/**
 * 用户端机构入驻申请创建请求。
 */
@Data
public class AppOrganizationApplicationCreateReq {

    @NotBlank(message = "申请类型不能为空")
    private String applicationType;

    private Long targetOrganizationId;

    @NotBlank(message = "机构名称不能为空")
    @Size(max = 100, message = "机构名称不能超过100个字符")
    private String organizationName;

    private String organizationType;

    private String licenseCode;

    private String contactName;

    private String contactPhone;

    private String contactEmail;

    private String province;

    private String city;

    private String address;

    @DecimalMin(value = "-90.0", message = "纬度不能小于-90")
    @DecimalMax(value = "90.0", message = "纬度不能大于90")
    private BigDecimal latitude;

    @DecimalMin(value = "-180.0", message = "经度不能小于-180")
    @DecimalMax(value = "180.0", message = "经度不能大于180")
    private BigDecimal longitude;

    private String introduction;

    private List<String> proofFiles;

    private String reason;
}
