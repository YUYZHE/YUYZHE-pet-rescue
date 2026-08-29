package com.yu.petrescue.animal.dto.resp;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 动物媒体响应。
 */
@Data
public class AnimalMediaResp {

    private Long id;
    private Long animalId;

    /** 预签名URL（前端渲染用） */
    private String mediaUrl;

    /** MinIO对象名（编辑/删除操作用） */
    private String objectName;

    private String mediaType;
    private String description;
    private Integer isCover;
    private Long uploadedBy;
    private LocalDateTime uploadedAt;
}
