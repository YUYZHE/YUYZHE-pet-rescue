package com.yu.petrescue.donation.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseIdEntity;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 捐赠流水记录实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_donation_record")
public class DonationRecordEntity extends BaseIdEntity {

    /**
     * 项目ID（逻辑关联 pr_donation_campaign.id）
     */
    @TableField("campaign_id")
    private Long campaignId;

    /**
     * 用户ID（逻辑关联 pr_user.id）
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 捐赠金额
     */
    @TableField("amount")
    private BigDecimal amount;

    /**
     * 支付方式
     */
    @TableField("payment_method")
    private String paymentMethod;

    /**
     * 三方流水号
     */
    @TableField("transaction_id")
    private String transactionId;

    /**
     * 0=待支付，1=已完成，2=已取消
     */
    @TableField("status")
    private Integer status;

    /**
     * 捐赠时间
     */
    @TableField("donate_at")
    private LocalDateTime donateAt;

    /**
     * 支付完成时间
     */
    @TableField("paid_at")
    private LocalDateTime paidAt;

    /**
     * 是否匿名展示
     */
    @TableField("anonymous")
    private Integer anonymous;

    /**
     * 备注
     */
    @TableField("remark")
    private String remark;

}
