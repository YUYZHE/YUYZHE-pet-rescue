package com.yu.petrescue.common.entity.enums;

import com.yu.petrescue.common.exception.ErrorCode;

/**
 * Oss 错误码常量类
 * <p>
 * 7000~7999
 */
public interface OssErrorCodeConstants {
    ErrorCode OSS_BUCKET_INIT_ERROR = new ErrorCode(7000, "初始化存储桶失败");
    ErrorCode OSS_FILE_EMPTY = new ErrorCode(7001, "文件不能为空");
    ErrorCode OSS_FILE_UPLOAD_ERROR = new ErrorCode(7002, "文件上传失败:{}");
    ErrorCode OSS_GET_FILE_URL_ERROR = new ErrorCode(7003, "生成预签名URL失败:{}");
    ErrorCode OSS_FILE_DEL_ERROR = new ErrorCode(7004, "文件删除失败:{}");
    ErrorCode OSS_STREAM_FILE_UPLOAD_ERROR = new ErrorCode(7005, "文件流式上传失败:{}");
    ErrorCode OSS_DOWNLOAD_ERROR = new ErrorCode(7006, "文件下载失败:{}");
    ErrorCode OSS_SIZE_EXCEEDS_LIMIT = new ErrorCode(7007, "文件大小超过限制，当前: {}MB，最大允许: {}MB");
    ErrorCode OSS_UNSUPPORTED_TYPES = new ErrorCode(7008, "不支持的文件类型:{}，当前模块允许: {}");
    ErrorCode OSS_FILE_EXTENSION_IS_INVALID = new ErrorCode(7009, "图片文件扩展名不合法: {}");
    ErrorCode OSS_SIGNATURE_UPLOAD_URL_FAILED = new ErrorCode(7010, "生成预签名上传URL失败: {}");
    ErrorCode OSS_ILLEGAL_BUSINESS_MODULE = new ErrorCode(7011, "非法的业务模块: {}");
}
