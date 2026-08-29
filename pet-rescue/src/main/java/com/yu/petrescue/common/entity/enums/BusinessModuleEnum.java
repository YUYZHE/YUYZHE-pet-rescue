package com.yu.petrescue.common.entity.enums;

import lombok.Getter;
import org.springframework.util.StringUtils;

import java.util.Arrays;

/**
 * 业务模块枚举 - 定义MinIO单桶内的文件夹前缀
 * <p>
 * 设计原则：
 * 1. folder 作为对象名的前缀，必须符合 S3 对象键规范
 * 2. 禁止以 / 开头或结尾，禁止连续 //
 * 3. 新增模块只需在此枚举中添加，全局生效
 */
@Getter
public enum BusinessModuleEnum {
    // ==================== 图片类 ====================
    USER_AVATAR("avatar", "用户头像", FileCategory.IMAGE),
    ANIMAL_IMAGE("animal/images", "动物图片", FileCategory.IMAGE),
    BANNER_IMAGE("banner/images", "轮播图", FileCategory.IMAGE),
    ADOPTION_CHECKIN_IMAGE("adoption/checkin/images", "领养打卡图片", FileCategory.IMAGE),
    CHAT_IMAGE("chat/images", "聊天图片", FileCategory.IMAGE),
    EVENT_COVER_IMAGE("event/covers", "活动封面图", FileCategory.IMAGE),
    EVENT_CONTENT_IMAGE("event/content/images", "活动正文图片", FileCategory.IMAGE),
    DONATION_COVER_IMAGE("donation/covers", "捐赠项目封面图", FileCategory.IMAGE),
    DONATION_CONTENT_IMAGE("donation/content/images", "捐赠项目正文图片", FileCategory.IMAGE),

    // ==================== 文档类 ====================
    CONTRACT_FILE("contract", "合同文件", FileCategory.DOCUMENT),
    INVOICE_FILE("invoice", "发票文件", FileCategory.DOCUMENT),
    CHAT_FILE("chat/files", "聊天文件", FileCategory.DOCUMENT),
    ORG_PROOF_FILE("organization/proofs", "机构入驻资质材料", FileCategory.DOCUMENT),

    // ==================== 媒体类 ====================
    ANIMAL_VIDEO("animal/videos", "动物视频", FileCategory.VIDEO),
    ADOPTION_CHECKIN_VIDEO("adoption/checkin/videos", "领养打卡视频", FileCategory.VIDEO),
    CHAT_VIDEO("chat/videos", "聊天视频", FileCategory.VIDEO),
    VIDEO_FILE("video", "视频文件", FileCategory.VIDEO),
    AUDIO_FILE("audio", "音频文件", FileCategory.AUDIO);

    /**
     * 桶内文件夹路径（对象名前缀）
     */
    private final String folder;

    /**
     * 模块描述
     */
    private final String desc;

    /**
     * 文件分类（用于后续统一处理，如图片压缩、视频转码等）
     */
    private final FileCategory category;

    BusinessModuleEnum(String folder, String desc, FileCategory category) {
        // 校验 folder 格式
        validateFolder(folder);
        this.folder = folder;
        this.desc = desc;
        this.category = category;
    }

    /**
     * 根据 folder 值获取枚举
     */
    public static BusinessModuleEnum fromFolder(String folder) {
        if (!StringUtils.hasText(folder)) {
            throw new IllegalArgumentException("folder 不能为空");
        }
        return Arrays.stream(values())
                .filter(e -> e.folder.equals(folder))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "未知的业务模块 folder: " + folder + "，请先在 BusinessModuleEnum 中定义"));
    }

    /**
     * 校验 folder 格式
     */
    private void validateFolder(String folder) {
        if (!StringUtils.hasText(folder)) {
            throw new IllegalArgumentException("folder 不能为空");
        }
        if (folder.startsWith("/") || folder.endsWith("/")) {
            throw new IllegalArgumentException("folder 不能以 / 开头或结尾: " + folder);
        }
        if (folder.contains("//")) {
            throw new IllegalArgumentException("folder 不能包含连续的 // : " + folder);
        }
        if (!folder.matches("^[a-z0-9]+(/[a-z0-9]+)*$")) {
            throw new IllegalArgumentException(
                    "folder 只能包含小写字母、数字和单斜杠: " + folder);
        }
    }

    /**
     * 构建完整的对象存储路径
     * 格式: {folder}/{yyyy}/{MM}/{dd}/{uuid}.{ext}
     *
     * @param originalFilename 原始文件名（用于提取扩展名）
     * @return 完整的对象名
     */
    public String buildObjectName(String originalFilename) {
        String datePath = java.time.LocalDate.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String ext = extractExtension(originalFilename);
        String uuid = java.util.UUID.randomUUID().toString().replace("-", "");

        return String.format("%s/%s/%s%s",
                this.folder, datePath, uuid, ext);
    }

    /**
     * 提取文件扩展名（包含点号）
     */
    private String extractExtension(String filename) {
        if (!StringUtils.hasText(filename)) {
            return "";
        }
        int lastDot = filename.lastIndexOf(".");
        return lastDot > 0 ? filename.substring(lastDot) : "";
    }

    /**
     * 文件分类枚举
     */
    @Getter
    public enum FileCategory {
        IMAGE("图片"),
        VIDEO("视频"),
        AUDIO("音频"),
        DOCUMENT("文档"),
        OTHER("其他");

        private final String desc;

        FileCategory(String desc) {
            this.desc = desc;
        }
    }
}
