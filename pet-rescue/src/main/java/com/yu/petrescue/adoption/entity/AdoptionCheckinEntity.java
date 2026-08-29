package com.yu.petrescue.adoption.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseTimeEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 领养回访打卡实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_adoption_checkin")
public class AdoptionCheckinEntity extends BaseTimeEntity {

    /**
     * 申请ID（逻辑关联 pr_adoption_application.id）
     */
    @TableField("application_id")
    private Long applicationId;

    /**
     * 打卡时间
     */
    @TableField("check_at")
    private LocalDateTime checkAt;

    /**
     * 文本内容
     */
    @TableField("content_text")
    private String contentText;

    /**
     * 照片URL
     */
    @TableField("photo_url")
    private String photoUrl;

    /**
     * 视频URL
     */
    @TableField("video_url")
    private String videoUrl;

    /**
     * 评分(1~5)
     */
    @TableField("rating")
    private Integer rating;

    /**
     * 备注
     */
    @TableField("remark")
    private String remark;

}
