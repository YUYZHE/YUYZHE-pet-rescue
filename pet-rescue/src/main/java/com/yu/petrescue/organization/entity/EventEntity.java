package com.yu.petrescue.organization.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseSoftDeleteEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 公益活动实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_event")
public class EventEntity extends BaseSoftDeleteEntity {

    /**
     * 机构ID（逻辑关联 pr_organization.id）
     */
    @TableField("organization_id")
    private Long organizationId;

    /**
     * 活动标题
     */
    @TableField("title")
    private String title;

    /**
     * 活动摘要
     */
    @TableField("description")
    private String description;

    /**
     * 活动富文本正文HTML
     */
    @TableField("content_html")
    private String contentHtml;

    /**
     * 封面图对象名
     */
    @TableField("cover_image")
    private String coverImage;

    /**
     * 活动地点
     */
    @TableField("location")
    private String location;

    /**
     * 活动类型：0=普通公益，1=志愿服务，2=领养宣传
     */
    @TableField("event_type")
    private Integer eventType;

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
     * 所需志愿者数量
     */
    @TableField("volunteers_needed")
    private Integer volunteersNeeded;

    /**
     * 筹款目标
     */
    @TableField("donation_goal")
    private BigDecimal donationGoal;

    /**
     * 0=pending,1=ongoing,2=finished,3=cancelled
     */
    @TableField("status")
    private Integer status;

}
