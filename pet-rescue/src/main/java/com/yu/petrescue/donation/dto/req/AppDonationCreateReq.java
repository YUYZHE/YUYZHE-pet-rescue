package com.yu.petrescue.donation.dto.req;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.Data;

/**
 * App端模拟捐赠请求。
 */
@Data
public class AppDonationCreateReq {

    @DecimalMin(value = "0.01", message = "捐赠金额必须大于0")
    private BigDecimal amount;

    @Size(max = 20, message = "支付方式不能超过20个字符")
    private String paymentMethod;

    @Size(max = 200, message = "留言不能超过200个字符")
    private String remark;

    private Boolean anonymous;
}
