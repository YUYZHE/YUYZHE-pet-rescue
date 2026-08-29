package com.yu.petrescue.animal.dto.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 机构端动物媒体关联请求。
 * <p>
 * 前端先通过 /file/upload 上传文件拿到 objectName，
 * 再调此接口将 objectName 关联到动物的媒体记录。
 */
@Data
public class OrgAnimalMediaCreateReq {

    /** MinIO 对象名（来自 /file/upload 的返回值） */
    @NotBlank(message = "objectName 不能为空")
    private String objectName;

    /** 媒体类型: image / video */
    @NotBlank(message = "mediaType 不能为空")
    private String mediaType;

    /** 媒体描述（可选） */
    private String description;

    /** 是否设为封面: 0=否, 1=是 */
    private Integer isCover;
}
