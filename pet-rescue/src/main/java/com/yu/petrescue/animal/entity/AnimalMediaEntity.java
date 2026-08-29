package com.yu.petrescue.animal.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseIdEntity;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 动物图片和视频实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_animal_media")
public class AnimalMediaEntity extends BaseIdEntity {

    /**
     * 动物ID（逻辑关联 pr_animal.id）
     */
    @TableField("animal_id")
    private Long animalId;

    /**
     * 媒体URL
     */
    @TableField("media_name")
    private String mediaUrl;

    /**
     * 媒体类型: image/video
     */
    @TableField("media_type")
    private String mediaType;

    /**
     * 媒体描述
     */
    @TableField("description")
    private String description;

    /**
     * 是否封面: 0=否,1=是
     */
    @TableField("is_cover")
    private Integer isCover;

    /**
     * 上传人用户ID（逻辑关联 pr_user.id）
     */
    @TableField("uploaded_by")
    private Long uploadedBy;

    /**
     * 上传时间
     */
    @TableField("uploaded_at")
    private LocalDateTime uploadedAt;

}
