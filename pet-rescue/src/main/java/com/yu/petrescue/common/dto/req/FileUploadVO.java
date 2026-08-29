package com.yu.petrescue.common.dto.req;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class FileUploadVO {
    /** 对象路径，业务表直接存这个字段 */
    private String objectName;
    
    /** 临时预览URL（1小时有效，仅用于上传后回显） */
    private String previewUrl;
}