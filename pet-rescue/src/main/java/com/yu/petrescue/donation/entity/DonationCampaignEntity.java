package com.yu.petrescue.donation.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseSoftDeleteEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 捐赠项目实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_donation_campaign")
public class DonationCampaignEntity extends BaseSoftDeleteEntity {

    /**
     * 机构ID（逻辑关联 pr_organization.id）
     */
    @TableField("organization_id")
    private Long organizationId;

    /**
     * 项目标题
     */
    @TableField("title")
    private String title;

    /**
     * 项目描述
     */
    @TableField("description")
    private String description;

    /**
     * 项目富文本详情HTML
     */
    @TableField("content_html")
    private String contentHtml;

    /**
     * 封面图对象名
     */
    @TableField("cover_image")
    private String coverImage;

    /**
     * 项目类型：0=日常救助，1=医疗救助，2=物资救助
     */
    @TableField("campaign_type")
    private Integer campaignType;

    /**
     * 开始时间
     */
    @TableField("start_at")
    private LocalDateTime startAt;

    /**
     * 结束时间
     */
    @TableField("end_at")
    private LocalDateTime endAt;

    /**
     * 目标金额
     */
    @TableField("target_amount")
    private BigDecimal targetAmount;

    /**
     * 已筹金额
     */
    @TableField("raised_amount")
    private BigDecimal raisedAmount;

    /**
     * 0=ongoing,1=completed,2=closed
     */
    @TableField("status")
    private Integer status;

}
