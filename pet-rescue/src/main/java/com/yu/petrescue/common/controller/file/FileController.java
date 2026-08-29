package com.yu.petrescue.common.controller.file;

import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.common.dto.req.FileUploadVO;
import com.yu.petrescue.common.entity.enums.BusinessModuleEnum;
import com.yu.petrescue.common.service.MinioStorageService;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.yu.petrescue.common.entity.enums.OssErrorCodeConstants.OSS_ILLEGAL_BUSINESS_MODULE;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;

@Slf4j
@RestController
@RequestMapping("/file")
@RequiredArgsConstructor
public class FileController {

    private final MinioStorageService minioService;

    /**
     * 通用上传接口
     * 所有业务线共用这一个接口
     *
     * @param file   文件
     * @param module 枚举名，如 USER_AVATAR / ANIMAL_IMAGE
     */
    @PostMapping("/upload")
    public ApiResponse<FileUploadVO> upload(@RequestParam("file") MultipartFile file,
                                            @RequestParam("module") String module) {
        log.info("收到文件上传请求，module={}，filename={}，contentType={}，size={}bytes",
                module,
                file == null ? null : file.getOriginalFilename(),
                file == null ? null : file.getContentType(),
                file == null ? null : file.getSize());

        // 校验并解析枚举
        BusinessModuleEnum bizModule;
        try {
            bizModule = BusinessModuleEnum.valueOf(module);
        } catch (IllegalArgumentException e) {
            throw exception(OSS_ILLEGAL_BUSINESS_MODULE, module);
        }

        // 上传（单桶 + 前缀）
        String objectName = minioService.upload(file, bizModule);

        // 生成临时预览URL（1小时有效，给前端上传后立刻展示用）
        String previewUrl = minioService.getPresignedUrl(objectName, 1);

        log.info("文件上传请求完成，module={}，objectName={}", module, objectName);
        return ApiResponse.success(new FileUploadVO(objectName, previewUrl));
    }

    /**
     * 删除文件（根据 objectName）
     */
    @DeleteMapping("/delete")
    public ApiResponse<Void> delete(@RequestParam("objectName") String objectName) {
        minioService.delete(objectName);
        return ApiResponse.ok();
    }

    /**
     * 批量获取预签名URL（核心接口）
     * 前端持有 objectName，渲染前调用此接口换取可访问的URL
     * <p>
     * 请求：["avatar/2026/04/23/a.jpg", "avatar/2026/04/23/b.jpg"]
     * 响应：{"avatar/2026/04/23/a.jpg": "http://minio/xxx?...", ...}
     */
    @PostMapping("/urls")
    public ApiResponse<Map<String, String>> batchGetUrls(@RequestBody List<String> objectNames) {
        if (CollectionUtils.isEmpty(objectNames)) {
            return ApiResponse.success(Collections.emptyMap());
        }

        // 去重，避免重复计算
        Map<String, String> result = objectNames.stream()
                .distinct()
                .filter(StringUtils::hasText)
                .collect(Collectors.toMap(
                        name -> name,
                        name -> minioService.getPresignedUrl(name, 24), // 默认24小时
                        (v1, v2) -> v1  // 处理重复key
                ));

        return ApiResponse.success(result);
    }

    /**
     * 单条获取（方便某些简单场景）
     */
    @GetMapping("/url")
    public ApiResponse<String> getUrl(@RequestParam("objectName") String objectName,
                                 @RequestParam(value = "hours", defaultValue = "24") int hours) {
        if (!StringUtils.hasText(objectName)) {
            return ApiResponse.success(null);
        }
        return ApiResponse.success(minioService.getPresignedUrl(objectName, hours));
    }

    /**
     * 稳定预览入口。
     *
     * <p>富文本正文不能直接保存临时签名 URL，否则过期后图片会失效。正文里保存该业务地址，
     * 浏览器访问时由后端即时换取 MinIO 临时 URL 并重定向。</p>
     */
    @GetMapping("/preview")
    public ResponseEntity<Void> preview(@RequestParam("objectName") String objectName,
                                        @RequestParam(value = "hours", defaultValue = "24") int hours) {
        if (!StringUtils.hasText(objectName)) {
            return ResponseEntity.notFound().build();
        }
        String url = minioService.getPresignedUrl(objectName, hours);
        return ResponseEntity.status(302)
                .header(HttpHeaders.LOCATION, URI.create(url).toString())
                .build();
    }

    /**
     * 稳定下载入口。
     *
     * <p>前端只保存 objectName，下载时由后端代理读取对象存储，避免临时 URL 过期导致按钮无响应。</p>
     */
    @GetMapping("/download")
    public ResponseEntity<InputStreamResource> download(@RequestParam("objectName") String objectName) {
        if (!StringUtils.hasText(objectName)) {
            return ResponseEntity.notFound().build();
        }
        String normalizedObjectName = objectName.trim();
        InputStream stream = minioService.download(normalizedObjectName);
        String filename = extractFilename(normalizedObjectName);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(filename, StandardCharsets.UTF_8)
                                .build()
                                .toString())
                .body(new InputStreamResource(stream));
    }

    private String extractFilename(String objectName) {
        int index = objectName.lastIndexOf('/');
        if (index >= 0 && index + 1 < objectName.length()) {
            return objectName.substring(index + 1);
        }
        return objectName;
    }

}
