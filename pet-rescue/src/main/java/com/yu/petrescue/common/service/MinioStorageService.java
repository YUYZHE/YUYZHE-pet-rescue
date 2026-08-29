package com.yu.petrescue.common.service;

import com.yu.petrescue.common.entity.enums.BusinessModuleEnum;
import com.yu.petrescue.config.oss.MinioConfig;
import io.minio.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.concurrent.TimeUnit;

import static com.yu.petrescue.common.entity.enums.OssErrorCodeConstants.*;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;

@Slf4j
@Service
@RequiredArgsConstructor
public class MinioStorageService {

    private final MinioClient minioClient;
    private final MinioConfig minioConfig;

    // ==================== 桶管理 ====================

    /**
     * 确保桶存在，不存在则创建
     */
    public void ensureBucketExists() throws Exception {
        String bucketName = minioConfig.getBucketName();
        boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
        if (!exists) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
            log.info("Bucket [{}] 创建成功", bucketName);
        }
    }

    // ==================== 上传核心方法 ====================

    /**
     * 上传文件（自动构建路径）
     *
     * @param file   文件
     * @param module 业务模块枚举
     * @return 完整的对象名（含前缀路径）
     */
    public String upload(MultipartFile file, BusinessModuleEnum module) {
        try {
            // 1. 前置校验
            validateFile(file, module);

            // 2. 构建对象路径: moduleFolder/yyyy/MM/dd/uuid.ext
            String objectName = module.buildObjectName(file.getOriginalFilename());

            // 3. 确保桶存在
            ensureBucketExists();

            // 4. 上传
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(minioConfig.getBucketName())
                    .object(objectName)
                    .stream(file.getInputStream(), file.getSize(), -1L)
                    .contentType(file.getContentType())
                    .build());

            log.info("文件上传成功 | module={} | objectName={} | size={}bytes", module.getFolder(), objectName, file.getSize());

            return objectName;

        } catch (Exception e) {
            log.error("文件上传失败 | module={}", module.getFolder());
            throw exception(OSS_FILE_UPLOAD_ERROR, e.getMessage());
        }
    }

    /**
     * 上传文件（流式，适用于非 MultipartFile 场景）
     */
    public String upload(InputStream stream, long size, String originalFilename, String contentType, BusinessModuleEnum module) {
        try {
            String objectName = module.buildObjectName(originalFilename);
            ensureBucketExists();

            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(minioConfig.getBucketName())
                    .object(objectName)
                    .stream(stream, size, -1L)
                    .contentType(contentType)
                    .build());

            return objectName;
        } catch (Exception e) {
            log.error("文件流式上传失败 | module={} | originalFilename={}", module.getFolder(), originalFilename);
            throw exception(OSS_STREAM_FILE_UPLOAD_ERROR, e.getMessage());
        }
    }

    // ==================== 下载与预览 ====================

    /**
     * 获取文件流（后端代理下载）
     */
    public InputStream download(String objectName) {
        try {
            return minioClient.getObject(GetObjectArgs.builder().bucket(minioConfig.getBucketName()).object(objectName).build());
        } catch (Exception e) {
            log.error("文件下载失败 | objectName={}", objectName);
            throw exception(OSS_DOWNLOAD_ERROR, e.getMessage());
        }
    }

    /**
     * 获取预签名访问URL（用于前端直接渲染图片/视频）
     *
     * @param objectName  对象名
     * @param expiryHours 有效期（小时）
     */
    public String getPresignedUrl(String objectName, int expiryHours) {
        try {
            return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder().method(Http.Method.GET).bucket(minioConfig.getBucketName()).object(objectName).expiry(expiryHours, TimeUnit.HOURS).build());
        } catch (Exception e) {
            log.error("生成预签名URL失败 | objectName={}", objectName);
            throw exception(OSS_GET_FILE_URL_ERROR, e.getMessage());
        }
    }

    /**
     * 获取预签名访问URL（使用默认有效期）
     */
    public String getPresignedUrl(String objectName) {
        return getPresignedUrl(objectName, 1);
    }

    /**
     * 获取预签名上传URL（前端直传）
     * 前端拿到此URL后直接 PUT 到 MinIO，不经过后端
     */
    public String getPresignedUploadUrl(String objectName, String contentType, int expiryMinutes) {
        try {
            return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder().method(Http.Method.PUT).bucket(minioConfig.getBucketName()).object(objectName).expiry(expiryMinutes, TimeUnit.MINUTES).build());
        } catch (Exception e) {
            log.error("生成预签名上传URL失败 | objectName={}", objectName);
            throw exception(OSS_SIGNATURE_UPLOAD_URL_FAILED, e.getMessage());
        }
    }

    // ==================== 删除 ====================

    /**
     * 删除文件
     */
    public void delete(String objectName) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder().bucket(minioConfig.getBucketName()).object(objectName).build());
            log.info("文件删除成功 | objectName={}", objectName);
        } catch (Exception e) {
            log.error("文件删除失败 | objectName={}", objectName);
            throw exception(OSS_FILE_DEL_ERROR, e.getMessage());
        }
    }

    /**
     * 批量删除（按前缀，如删除某业务模块下所有文件 - 慎用）
     */
    public void deleteByPrefix(String prefix) {
        // 使用 removeObjects 批量删除
        // 生产环境建议异步处理
    }

    // ==================== 校验方法 ====================

    /**
     * 文件上传前置校验
     */
    private void validateFile(MultipartFile file, BusinessModuleEnum module) {
        if (file == null || file.isEmpty()) {
            throw exception(OSS_FILE_EMPTY);
        }

        // 1. 大小校验
        long maxSizeMb = minioConfig.getSizeLimitMb().getOrDefault(module.getFolder(), 10);
        long maxSizeBytes = maxSizeMb * 1024 * 1024;
        if (file.getSize() > maxSizeBytes) {
            log.error("文件大小超过限制 | module={} | size={}bytes | maxSize={}MB", module.getFolder(), file.getSize(), maxSizeMb);
            throw exception(OSS_SIZE_EXCEEDS_LIMIT, file.getSize() / 1024.0 / 1024.0, maxSizeMb);
        }

        // 2. 类型校验（基于配置）
        String allowedTypesStr = minioConfig.getAllowedTypes().get(module.getFolder());
        if (StringUtils.hasText(allowedTypesStr)) {
            String[] allowedTypes = allowedTypesStr.split(",");
            boolean typeMatched = false;
            String fileContentType = file.getContentType();
            for (String type : allowedTypes) {
                if (type.trim().equalsIgnoreCase(fileContentType)) {
                    typeMatched = true;
                    break;
                }
            }
            if (!typeMatched) {
                log.error("不支持的文件类型 | module={} | contentType={} | allowedTypes={}", module.getFolder(), fileContentType, allowedTypesStr);
                throw exception(OSS_UNSUPPORTED_TYPES, fileContentType, allowedTypesStr);
            }
        }

        // 3. 扩展名校验（防篡改）
        String ext = getExtension(file.getOriginalFilename());
        if (module.getCategory() == BusinessModuleEnum.FileCategory.IMAGE) {
            if (!isImageExtension(ext)) {
                log.error("图片文件扩展名不合法 | originalFilename={} | ext={}", file.getOriginalFilename(), ext);
                throw exception(OSS_FILE_EXTENSION_IS_INVALID, ext);
            }
        }
    }

    private String getExtension(String filename) {
        if (!StringUtils.hasText(filename)) return "";
        int lastDot = filename.lastIndexOf(".");
        return lastDot > 0 ? filename.substring(lastDot + 1).toLowerCase() : "";
    }

    private boolean isImageExtension(String ext) {
        return "jpg".equals(ext) || "jpeg".equals(ext) || "png".equals(ext) || "gif".equals(ext) || "webp".equals(ext) || "avif".equals(ext);
    }
}