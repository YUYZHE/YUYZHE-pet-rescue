package com.yu.petrescue.donation.dto.resp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * Donation record shown in the mobile user center.
 */
@Data
public class AppDonationRecordResp {

    private Long id;

    private Long campaignId;

    private String campaignTitle;

    private BigDecimal amount;

    private String paymentMethod;

    private String transactionId;

    private Integer status;

    private String statusText;

    private LocalDateTime donateAt;

    private LocalDateTime paidAt;

    private String remark;
}
