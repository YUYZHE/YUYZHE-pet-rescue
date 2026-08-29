package com.yu.petrescue.donation.dto.resp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 机构端捐赠流水响应。
 */
@Data
public class OrgDonationRecordResp {

    private Long id;
    private Long campaignId;
    private String campaignTitle;
    private Long userId;
    private String username;
    private BigDecimal amount;
    private String paymentMethod;
    private String transactionId;
    private Integer status;
    private String statusText;
    private LocalDateTime donateAt;
    private LocalDateTime paidAt;
    private Integer anonymous;
    private String remark;
}
