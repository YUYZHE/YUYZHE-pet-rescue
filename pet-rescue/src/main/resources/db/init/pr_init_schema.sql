/*
 Navicat Premium Data Transfer

 Source Server         : MySQL
 Source Server Type    : MySQL
 Source Server Version : 80033 (8.0.33)
 Source Host           : localhost:3306
 Source Schema         : pet-rescue

 Target Server Type    : MySQL
 Target Server Version : 80033 (8.0.33)
 File Encoding         : 65001

 Date: 20/06/2026 20:56:00
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for pr_adoption_agreement
-- ----------------------------
DROP TABLE IF EXISTS `pr_adoption_agreement`;
CREATE TABLE `pr_adoption_agreement`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '协议主键',
  `application_id` bigint UNSIGNED NOT NULL COMMENT '申请ID（逻辑关联 pr_adoption_application.id）',
  `agreement_type` tinyint NOT NULL COMMENT '0=trial,1=formal',
  `file_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '协议文件URL',
  `user_signature` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '领养人签名',
  `organization_signature` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '机构签名',
  `sign_status` tinyint NOT NULL DEFAULT 0 COMMENT '0=draft,1=signed',
  `signed_at` datetime NULL DEFAULT NULL COMMENT '签署时间（未签署可为空）',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_pr_adoption_agreement_app_id`(`application_id` ASC) USING BTREE,
  INDEX `idx_pr_adoption_agreement_sign_status`(`sign_status` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '领养协议表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_adoption_application
-- ----------------------------
DROP TABLE IF EXISTS `pr_adoption_application`;
CREATE TABLE `pr_adoption_application`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '领养申请主键',
  `user_id` bigint UNSIGNED NOT NULL COMMENT '申请人ID（逻辑关联 pr_user.id）',
  `animal_id` bigint UNSIGNED NOT NULL COMMENT '目标动物ID（逻辑关联 pr_animal.id）',
  `organization_id` bigint UNSIGNED NOT NULL COMMENT '机构ID（逻辑关联 pr_organization.id）',
  `match_score` decimal(5, 4) NOT NULL DEFAULT 0.0000 COMMENT '匹配分数(0~1)',
  `current_status` tinyint NOT NULL DEFAULT 0 COMMENT '0=pending_review,1=scheduled,2=interview,3=trial,4=pending_confirm,5=approved,6=rejected,7=cancelled',
  `apply_note` varchar(300) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '申请备注',
  `apply_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_pr_adoption_app_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_pr_adoption_app_animal_id`(`animal_id` ASC) USING BTREE,
  INDEX `idx_pr_adoption_app_org_id`(`organization_id` ASC) USING BTREE,
  INDEX `idx_pr_adoption_app_status`(`current_status` ASC) USING BTREE,
  INDEX `idx_pr_adoption_app_user_animal_status`(`user_id` ASC, `animal_id` ASC, `current_status` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 11 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '领养申请表（当前状态）' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_adoption_checkin
-- ----------------------------
DROP TABLE IF EXISTS `pr_adoption_checkin`;
CREATE TABLE `pr_adoption_checkin`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '回访主键',
  `application_id` bigint UNSIGNED NOT NULL COMMENT '申请ID（逻辑关联 pr_adoption_application.id）',
  `check_at` datetime NOT NULL COMMENT '打卡时间',
  `content_text` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '文本内容',
  `photo_url` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '照片URL；多图时存储JSON数组',
  `video_url` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '视频URL；多视频时存储JSON数组',
  `rating` tinyint NULL DEFAULT NULL COMMENT '评分(1~5)',
  `remark` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_pr_adoption_checkin_app_id`(`application_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 6 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '领养回访打卡表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_adoption_history
-- ----------------------------
DROP TABLE IF EXISTS `pr_adoption_history`;
CREATE TABLE `pr_adoption_history`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '历史记录主键',
  `application_id` bigint UNSIGNED NOT NULL COMMENT '申请ID（逻辑关联 pr_adoption_application.id）',
  `from_status` tinyint NULL DEFAULT NULL COMMENT '原状态',
  `to_status` tinyint NOT NULL COMMENT '新状态',
  `operator_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '操作人ID（逻辑关联 pr_user.id）',
  `operation_note` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '操作备注',
  `operation_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_pr_adoption_history_app_id`(`application_id` ASC) USING BTREE,
  INDEX `idx_pr_adoption_history_operator_id`(`operator_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 42 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '领养状态流转历史表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_adoption_trial
-- ----------------------------
DROP TABLE IF EXISTS `pr_adoption_trial`;
CREATE TABLE `pr_adoption_trial`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '试养记录主键',
  `application_id` bigint UNSIGNED NOT NULL COMMENT '申请ID（逻辑关联 pr_adoption_application.id）',
  `start_at` datetime NOT NULL COMMENT '试养开始时间',
  `end_at` datetime NOT NULL COMMENT '试养结束时间',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0=ongoing,1=completed,2=terminated',
  `evaluation` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '管理员评价',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_pr_adoption_trial_application_id`(`application_id` ASC) USING BTREE,
  INDEX `idx_pr_adoption_trial_status`(`status` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '试养记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_animal
-- ----------------------------
DROP TABLE IF EXISTS `pr_animal`;
CREATE TABLE `pr_animal`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '动物主键',
  `organization_id` bigint UNSIGNED NOT NULL COMMENT '所属机构ID（逻辑关联 pr_organization.id）',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '动物名称',
  `species` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '物种（猫/狗等）',
  `breed` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '品种',
  `gender` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '性别: M/F',
  `birth_date` date NULL DEFAULT NULL COMMENT '出生日期（或估算）',
  `color` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '毛色',
  `weight_kg` decimal(6, 2) NULL DEFAULT NULL COMMENT '体重kg',
  `size` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '体型（小/中/大）',
  `personality_type_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '性格类型ID（逻辑关联 pr_personality_type.id）',
  `health_status` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '健康状态',
  `sterilized` tinyint NOT NULL DEFAULT 0 COMMENT '是否绝育: 0=否,1=是',
  `vaccination_status` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '疫苗状态',
  `rescue_date` date NULL DEFAULT NULL COMMENT '救助日期',
  `intake_reason` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '收容原因',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '0=draft,1=adoptable,2=reserved,3=trial,4=adopted,5=offline',
  `view_count` int NOT NULL DEFAULT 0 COMMENT '详情浏览次数',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '软删除标记',
  `activity_level` tinyint NULL DEFAULT NULL COMMENT '宠物活跃度: 1=低,2=中,3=高',
  `care_difficulty` tinyint NULL DEFAULT NULL COMMENT '照护难度: 1=低,2=中,3=高',
  `good_with_children` tinyint NOT NULL DEFAULT 0 COMMENT '是否适合有儿童家庭: 0=未知/否,1=是',
  `good_with_elderly` tinyint NOT NULL DEFAULT 0 COMMENT '是否适合有老人家庭: 0=未知/否,1=是',
  `need_company_level` tinyint NULL DEFAULT NULL COMMENT '陪伴需求: 1=低,2=中,3=高',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_pr_animal_status`(`status` ASC) USING BTREE,
  INDEX `idx_pr_animal_species`(`species` ASC) USING BTREE,
  INDEX `idx_pr_animal_org_id`(`organization_id` ASC) USING BTREE,
  INDEX `idx_pr_animal_personality_id`(`personality_type_id` ASC) USING BTREE,
  INDEX `idx_pr_animal_reco_filter`(`status` ASC, `is_deleted` ASC, `species` ASC, `size` ASC, `activity_level` ASC) USING BTREE,
  INDEX `idx_pr_animal_org_status_updated`(`organization_id` ASC, `status` ASC, `updated_at` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 122 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '动物档案主表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_animal_health_record
-- ----------------------------
DROP TABLE IF EXISTS `pr_animal_health_record`;
CREATE TABLE `pr_animal_health_record`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '健康记录主键',
  `animal_id` bigint UNSIGNED NOT NULL COMMENT '动物ID（逻辑关联 pr_animal.id）',
  `examination_date` date NULL DEFAULT NULL COMMENT '检查日期',
  `veterinarian` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '兽医姓名',
  `weight_kg` decimal(6, 2) NULL DEFAULT NULL COMMENT '检查时体重kg',
  `health_details` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '健康详情',
  `vaccines_administered` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '已接种疫苗',
  `surgery_details` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '手术信息',
  `remark` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_pr_animal_health_animal_id`(`animal_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 22 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '动物健康记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_animal_media
-- ----------------------------
DROP TABLE IF EXISTS `pr_animal_media`;
CREATE TABLE `pr_animal_media`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '媒体主键',
  `animal_id` bigint UNSIGNED NOT NULL COMMENT '动物ID（逻辑关联 pr_animal.id）',
  `media_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '媒体名（minio里objectName）',
  `media_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '媒体类型: image/video',
  `description` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '媒体描述',
  `is_cover` tinyint NOT NULL DEFAULT 0 COMMENT '是否封面: 0=否,1=是',
  `uploaded_by` bigint UNSIGNED NULL DEFAULT NULL COMMENT '上传人用户ID（逻辑关联 pr_user.id）',
  `uploaded_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_pr_animal_media_animal_id`(`animal_id` ASC) USING BTREE,
  INDEX `idx_pr_animal_media_upload_user`(`uploaded_by` ASC) USING BTREE,
  INDEX `idx_pr_animal_media_cover`(`animal_id` ASC, `is_cover` ASC, `media_type` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 128 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '动物图片和视频表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_chat_message
-- ----------------------------
DROP TABLE IF EXISTS `pr_chat_message`;
CREATE TABLE `pr_chat_message`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '消息主键',
  `session_id` bigint UNSIGNED NOT NULL COMMENT '会话ID（逻辑关联 pr_chat_session.id）',
  `sender_id` bigint UNSIGNED NOT NULL COMMENT '发送者ID（逻辑关联 pr_user.id）',
  `sender_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'user' COMMENT '发送身份: user=用户,org_admin=机构管理员',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '消息内容',
  `content_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT 'text/image/file',
  `attachment_object_name` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '附件对象名（MinIO objectName）',
  `attachment_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '附件原始文件名',
  `attachment_size` bigint UNSIGNED NULL DEFAULT NULL COMMENT '附件大小（bytes）',
  `attachment_mime_type` varchar(120) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '附件MIME类型',
  `send_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_pr_chat_message_session_id`(`session_id` ASC) USING BTREE,
  INDEX `idx_pr_chat_message_sender_id`(`sender_id` ASC) USING BTREE,
  INDEX `idx_pr_chat_message_send_at`(`send_at` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 63 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '聊天消息表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_chat_message_read
-- ----------------------------
DROP TABLE IF EXISTS `pr_chat_message_read`;
CREATE TABLE `pr_chat_message_read`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '已读回执主键',
  `message_id` bigint UNSIGNED NOT NULL COMMENT '消息ID（逻辑关联 pr_chat_message.id）',
  `reader_id` bigint UNSIGNED NOT NULL COMMENT '阅读人ID（逻辑关联 pr_user.id）',
  `read_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '阅读时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_pr_chat_message_read_msg_reader`(`message_id` ASC, `reader_id` ASC) USING BTREE,
  INDEX `idx_pr_chat_message_read_reader_id`(`reader_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '消息已读回执表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_chat_participant
-- ----------------------------
DROP TABLE IF EXISTS `pr_chat_participant`;
CREATE TABLE `pr_chat_participant`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '参与关系主键',
  `session_id` bigint UNSIGNED NOT NULL COMMENT '会话ID（逻辑关联 pr_chat_session.id）',
  `user_id` bigint UNSIGNED NOT NULL COMMENT '用户ID（逻辑关联 pr_user.id）',
  `join_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
  `last_read_at` datetime NULL DEFAULT NULL COMMENT '最后已读时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_pr_chat_participant_session_user`(`session_id` ASC, `user_id` ASC) USING BTREE,
  INDEX `idx_pr_chat_participant_user_id`(`user_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 9 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '聊天参与者表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_chat_session
-- ----------------------------
DROP TABLE IF EXISTS `pr_chat_session`;
CREATE TABLE `pr_chat_session`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '会话主键',
  `session_type` tinyint NOT NULL COMMENT '0=private,1=group',
  `session_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '会话名称',
  `business_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'general' COMMENT '业务类型: general/animal_consultation',
  `animal_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '咨询关联动物ID（逻辑关联 pr_animal.id）',
  `organization_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '咨询关联机构ID（逻辑关联 pr_organization.id）',
  `created_by` bigint UNSIGNED NULL DEFAULT NULL COMMENT '创建人ID（逻辑关联 pr_user.id）',
  `last_message_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '最后一条消息ID（逻辑关联 pr_chat_message.id）',
  `last_message_preview` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '最后消息摘要',
  `last_message_at` datetime NULL DEFAULT NULL COMMENT '最后消息时间',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态: 0=closed,1=active',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_pr_chat_consultation_creator_animal_org`(`business_type` ASC, `created_by` ASC, `animal_id` ASC, `organization_id` ASC) USING BTREE,
  INDEX `idx_pr_chat_session_creator`(`created_by` ASC) USING BTREE,
  INDEX `idx_pr_chat_session_business`(`business_type` ASC, `animal_id` ASC, `organization_id` ASC) USING BTREE,
  INDEX `idx_pr_chat_session_org_last`(`organization_id` ASC, `last_message_at` ASC) USING BTREE,
  INDEX `idx_pr_chat_session_last_message_at`(`last_message_at` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '聊天会话表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_donation_campaign
-- ----------------------------
DROP TABLE IF EXISTS `pr_donation_campaign`;
CREATE TABLE `pr_donation_campaign`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '捐赠项目主键',
  `organization_id` bigint UNSIGNED NOT NULL COMMENT '机构ID（逻辑关联 pr_organization.id）',
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '项目标题',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '项目描述',
  `content_html` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '捐赠项目富文本详情HTML',
  `cover_image` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '封面图对象名',
  `campaign_type` tinyint NOT NULL DEFAULT 0 COMMENT '项目类型：0=日常救助，1=医疗救助，2=物资救助',
  `start_at` datetime NOT NULL COMMENT '开始时间',
  `end_at` datetime NOT NULL COMMENT '结束时间',
  `target_amount` decimal(12, 2) NOT NULL DEFAULT 0.00 COMMENT '目标金额',
  `raised_amount` decimal(12, 2) NOT NULL DEFAULT 0.00 COMMENT '已筹金额',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0=ongoing,1=completed,2=closed',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '软删除标记: 0=否, 1=是',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_pr_donation_campaign_org_status`(`organization_id` ASC, `status` ASC) USING BTREE,
  INDEX `idx_pr_donation_campaign_type_status`(`campaign_type` ASC, `status` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '捐赠项目表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_donation_record
-- ----------------------------
DROP TABLE IF EXISTS `pr_donation_record`;
CREATE TABLE `pr_donation_record`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '捐赠记录主键',
  `campaign_id` bigint UNSIGNED NOT NULL COMMENT '项目ID（逻辑关联 pr_donation_campaign.id）',
  `user_id` bigint UNSIGNED NOT NULL COMMENT '用户ID（逻辑关联 pr_user.id）',
  `amount` decimal(12, 2) NOT NULL COMMENT '捐赠金额',
  `payment_method` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '支付方式',
  `transaction_id` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '三方流水号',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '0=待支付，1=已完成，2=已取消',
  `donate_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '捐赠时间',
  `paid_at` datetime NULL DEFAULT NULL COMMENT '支付完成时间',
  `anonymous` tinyint NOT NULL DEFAULT 0 COMMENT '是否匿名展示',
  `remark` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_pr_donation_record_campaign_id`(`campaign_id` ASC) USING BTREE,
  INDEX `idx_pr_donation_record_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_pr_donation_record_donate_at`(`donate_at` ASC) USING BTREE,
  INDEX `idx_pr_donation_record_status`(`status` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '捐赠流水记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_event
-- ----------------------------
DROP TABLE IF EXISTS `pr_event`;
CREATE TABLE `pr_event`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '活动主键',
  `organization_id` bigint UNSIGNED NOT NULL COMMENT '机构ID（逻辑关联 pr_organization.id）',
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '活动标题',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '活动摘要',
  `content_html` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '活动富文本正文HTML',
  `cover_image` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '封面图对象名',
  `location` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '活动地点',
  `event_type` tinyint NOT NULL DEFAULT 0 COMMENT '活动类型：0=普通公益，1=志愿服务，2=领养宣传',
  `start_at` datetime NOT NULL COMMENT '开始时间',
  `end_at` datetime NOT NULL COMMENT '结束时间',
  `volunteers_needed` int NOT NULL DEFAULT 0 COMMENT '所需志愿者数量',
  `donation_goal` decimal(12, 2) NOT NULL DEFAULT 0.00 COMMENT '筹款目标',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0=pending,1=ongoing,2=finished,3=cancelled',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '软删除标记: 0=否, 1=是',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_pr_event_org_status`(`organization_id` ASC, `status` ASC) USING BTREE,
  INDEX `idx_pr_event_start_at`(`start_at` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '公益活动表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_event_participant
-- ----------------------------
DROP TABLE IF EXISTS `pr_event_participant`;
CREATE TABLE `pr_event_participant`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '参与记录主键',
  `event_id` bigint UNSIGNED NOT NULL COMMENT '活动ID（逻辑关联 pr_event.id）',
  `user_id` bigint UNSIGNED NOT NULL COMMENT '用户ID（逻辑关联 pr_user.id）',
  `role_name` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '参与角色 volunteer/donor/attendee',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0=applied,1=approved,2=rejected,3=attended',
  `joined_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '报名时间',
  `remark` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_pr_event_participant_event_user`(`event_id` ASC, `user_id` ASC) USING BTREE,
  INDEX `idx_pr_event_participant_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_pr_event_participant_status`(`status` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '活动参与者关联表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_notification
-- ----------------------------
DROP TABLE IF EXISTS `pr_notification`;
CREATE TABLE `pr_notification`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '通知主键',
  `recipient_id` bigint UNSIGNED NOT NULL COMMENT '接收用户ID（逻辑关联 pr_user.id）',
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '通知标题',
  `content` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '通知内容',
  `type` tinyint NOT NULL COMMENT '0=system,1=adoption,2=event,3=donation',
  `reference_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '业务对象ID（逻辑关联）',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0=unread,1=read',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `read_at` datetime NULL DEFAULT NULL COMMENT '已读时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_pr_notification_recipient_status`(`recipient_id` ASC, `status` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '系统通知表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_organization
-- ----------------------------
DROP TABLE IF EXISTS `pr_organization`;
CREATE TABLE `pr_organization`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '机构主键',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '机构名称（唯一）',
  `type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '机构类型',
  `license_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '机构资质编号（唯一，可空）',
  `contact_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系人',
  `contact_phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系电话',
  `contact_email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系邮箱',
  `province` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '省份',
  `city` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '城市',
  `address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '详细地址',
  `latitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '机构纬度，用于附近推荐和距离排序',
  `longitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '机构经度，用于附近推荐和距离排序',
  `introduction` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '机构简介',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0=pending,1=active,2=disabled',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '软删除标记',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_pr_organization_name_deleted`(`name` ASC, `is_deleted` ASC) USING BTREE,
  UNIQUE INDEX `uk_pr_organization_license_deleted`(`license_code` ASC, `is_deleted` ASC) USING BTREE,
  INDEX `idx_pr_organization_status`(`status` ASC) USING BTREE,
  INDEX `idx_pr_organization_city_status`(`city` ASC, `status` ASC) USING BTREE,
  INDEX `idx_pr_organization_geo`(`latitude` ASC, `longitude` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 18 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '救助机构信息表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_organization_admin
-- ----------------------------
DROP TABLE IF EXISTS `pr_organization_admin`;
CREATE TABLE `pr_organization_admin`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '机构管理员关联主键',
  `organization_id` bigint UNSIGNED NOT NULL COMMENT '机构ID（逻辑关联 pr_organization.id）',
  `user_id` bigint UNSIGNED NOT NULL COMMENT '管理员用户ID（逻辑关联 pr_user.id）',
  `role_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'owner' COMMENT '机构人员角色：owner=创建人，admin=管理员，staff=普通员工',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态: 0=disabled,1=active',
  `assigned_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '分配时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_pr_org_admin_org_user`(`organization_id` ASC, `user_id` ASC) USING BTREE,
  INDEX `idx_pr_org_admin_user_status`(`user_id` ASC, `status` ASC) USING BTREE,
  INDEX `idx_pr_org_admin_org_status`(`organization_id` ASC, `status` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 19 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '机构管理员关联表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_organization_application
-- ----------------------------
DROP TABLE IF EXISTS `pr_organization_application`;
CREATE TABLE `pr_organization_application`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '机构入驻申请主键',
  `applicant_user_id` bigint UNSIGNED NOT NULL COMMENT '申请人用户ID（逻辑关联 pr_user.id）',
  `application_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '申请类型：new_org=新建机构，bind_existing=绑定已有机构',
  `target_organization_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '目标机构ID，绑定已有机构时填写',
  `organization_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '申请机构名称',
  `organization_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '机构类型',
  `license_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '机构资质编号',
  `contact_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系人',
  `contact_phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系电话',
  `contact_email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系邮箱',
  `province` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '省份',
  `city` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '城市',
  `address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '详细地址',
  `latitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '机构纬度',
  `longitude` decimal(10, 7) NULL DEFAULT NULL COMMENT '机构经度',
  `introduction` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '机构简介',
  `proof_files` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '资质材料URL，JSON数组',
  `reason` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '申请说明',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态：0=待审核，1=已通过，2=已拒绝',
  `review_remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '审核备注',
  `reviewer_user_id` bigint UNSIGNED NULL DEFAULT NULL COMMENT '审核人用户ID',
  `reviewed_at` datetime NULL DEFAULT NULL COMMENT '审核时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_pr_org_application_applicant_status`(`applicant_user_id` ASC, `status` ASC) USING BTREE,
  INDEX `idx_pr_org_application_status_created`(`status` ASC, `created_at` ASC) USING BTREE,
  INDEX `idx_pr_org_application_target`(`target_organization_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 11 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '机构入驻申请表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_permission
-- ----------------------------
DROP TABLE IF EXISTS `pr_permission`;
CREATE TABLE `pr_permission`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '权限主键',
  `code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '权限编码（唯一）',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '权限名称',
  `description` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '权限描述',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '软删除标记: 0=否, 1=是',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_pr_permission_code_deleted`(`code` ASC, `is_deleted` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 8 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '权限字典表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_personality_type
-- ----------------------------
DROP TABLE IF EXISTS `pr_personality_type`;
CREATE TABLE `pr_personality_type`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '性格类型主键',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '性格类型名称（唯一）',
  `description` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '性格类型说明',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '软删除标记: 0=否, 1=是',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_pr_personality_type_name_deleted`(`name` ASC, `is_deleted` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 11 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '宠物性格类型字典表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_recommendation_result
-- ----------------------------
DROP TABLE IF EXISTS `pr_recommendation_result`;
CREATE TABLE `pr_recommendation_result`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '推荐记录主键',
  `user_id` bigint UNSIGNED NOT NULL COMMENT '用户ID（逻辑关联 pr_user.id）',
  `animal_id` bigint UNSIGNED NOT NULL COMMENT '动物ID（逻辑关联 pr_animal.id）',
  `score` decimal(5, 4) NOT NULL COMMENT '推荐分数(0~1)',
  `algorithm_version` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '算法版本',
  `computed_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '计算时间',
  `reason` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '推荐理由摘要',
  `score_detail` json NULL COMMENT '分项得分明细',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_pr_recommendation_user_animal_alg`(`user_id` ASC, `animal_id` ASC, `algorithm_version` ASC) USING BTREE,
  INDEX `idx_pr_recommendation_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_pr_recommendation_animal_id`(`animal_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 8009 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '推荐结果缓存表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_role
-- ----------------------------
DROP TABLE IF EXISTS `pr_role`;
CREATE TABLE `pr_role`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '角色主键',
  `code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '角色编码（唯一）',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '角色名称',
  `description` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '角色描述',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '软删除标记: 0=否, 1=是',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_pr_role_code_deleted`(`code` ASC, `is_deleted` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色字典表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_role_permission
-- ----------------------------
DROP TABLE IF EXISTS `pr_role_permission`;
CREATE TABLE `pr_role_permission`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '关联主键',
  `role_id` bigint UNSIGNED NOT NULL COMMENT '角色ID（逻辑关联 pr_role.id）',
  `permission_id` bigint UNSIGNED NOT NULL COMMENT '权限ID（逻辑关联 pr_permission.id）',
  `granted_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_pr_role_permission_role_perm`(`role_id` ASC, `permission_id` ASC) USING BTREE,
  INDEX `idx_pr_role_permission_role_id`(`role_id` ASC) USING BTREE,
  INDEX `idx_pr_role_permission_perm_id`(`permission_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 20 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色-权限关联表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_user
-- ----------------------------
DROP TABLE IF EXISTS `pr_user`;
CREATE TABLE `pr_user`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户主键',
  `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '登录用户名（唯一）',
  `password_hash` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '密码哈希（禁止明文）',
  `password_set` tinyint NOT NULL DEFAULT 1 COMMENT '是否已设置登录密码: 0=否,1=是',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '手机号（唯一，可空）',
  `phone_verified` tinyint NOT NULL DEFAULT 0 COMMENT '手机号是否已验证: 0=否,1=是',
  `email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '邮箱（唯一，可空）',
  `email_verified` tinyint NOT NULL DEFAULT 0 COMMENT '邮箱是否已验证: 0=否,1=是',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '0=disabled,1=active,2=locked',
  `registered_from` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '注册来源',
  `agreement_version` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '注册时同意的协议版本',
  `last_login_at` datetime NULL DEFAULT NULL COMMENT '最后登录时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '软删除标记: 0=否,1=是',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_pr_user_username_deleted`(`username` ASC, `is_deleted` ASC) USING BTREE,
  UNIQUE INDEX `uk_pr_user_phone_deleted`(`phone` ASC, `is_deleted` ASC) USING BTREE,
  UNIQUE INDEX `uk_pr_user_email_deleted`(`email` ASC, `is_deleted` ASC) USING BTREE,
  INDEX `idx_pr_user_status`(`status` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 63 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户主表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_user_animal_interaction
-- ----------------------------
DROP TABLE IF EXISTS `pr_user_animal_interaction`;
CREATE TABLE `pr_user_animal_interaction`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户-宠物行为主键',
  `user_id` bigint UNSIGNED NOT NULL COMMENT '用户ID（逻辑关联 pr_user.id）',
  `animal_id` bigint UNSIGNED NOT NULL COMMENT '宠物ID（逻辑关联 pr_animal.id）',
  `action_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '行为类型: view/favorite/apply/skip/share',
  `weight` decimal(5, 2) NOT NULL DEFAULT 1.00 COMMENT '行为权重',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '行为时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_pr_uai_user_animal_action`(`user_id` ASC, `animal_id` ASC, `action_type` ASC) USING BTREE,
  INDEX `idx_pr_uai_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_pr_uai_animal_id`(`animal_id` ASC) USING BTREE,
  INDEX `idx_pr_uai_user_animal`(`user_id` ASC, `animal_id` ASC) USING BTREE,
  INDEX `idx_pr_uai_action_type`(`action_type` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1006 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户-动物行为表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_user_profile
-- ----------------------------
DROP TABLE IF EXISTS `pr_user_profile`;
CREATE TABLE `pr_user_profile`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '画像主键',
  `user_id` bigint UNSIGNED NOT NULL COMMENT '用户ID（逻辑关联 pr_user.id）',
  `real_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '真实姓名',
  `gender` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '性别: M/F/O',
  `birth_date` date NULL DEFAULT NULL COMMENT '出生日期',
  `occupation` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '职业',
  `province` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '省份',
  `city` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '城市',
  `address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '详细地址',
  `home_size` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '住房面积/户型',
  `pet_experience` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '养宠经验',
  `daily_activity` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '日常活动量',
  `has_children` tinyint NOT NULL DEFAULT 0 COMMENT '家庭中是否有儿童',
  `has_elderly` tinyint NOT NULL DEFAULT 0 COMMENT '家庭中是否有老人',
  `hobbies` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '兴趣爱好（逗号分隔）',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '软删除标记: 0=否, 1=是',
  `avatar` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '用户头像（存objectName）',
  `preferred_species` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '偏好物种: cat/dog/any',
  `preferred_size` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '偏好体型: small/medium/large/any',
  `activity_level` tinyint NULL DEFAULT NULL COMMENT '用户活动量: 1=低,2=中,3=高',
  `pet_experience_level` tinyint NULL DEFAULT NULL COMMENT '养宠经验: 0=无,1=少量,2=丰富',
  `housing_type` tinyint NULL DEFAULT NULL COMMENT '住房类型: 1=公寓,2=住宅,3=带院',
  `care_time_level` tinyint NULL DEFAULT NULL COMMENT '每日照护时间: 1=少,2=中,3=多',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_pr_user_profile_user_id_deleted`(`user_id` ASC, `is_deleted` ASC) USING BTREE,
  INDEX `idx_pr_user_profile_city`(`city` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 62 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户画像扩展信息表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_user_role
-- ----------------------------
DROP TABLE IF EXISTS `pr_user_role`;
CREATE TABLE `pr_user_role`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '关联主键',
  `user_id` bigint UNSIGNED NOT NULL COMMENT '用户ID（逻辑关联 pr_user.id）',
  `role_id` bigint UNSIGNED NOT NULL COMMENT '角色ID（逻辑关联 pr_role.id）',
  `assigned_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '分配时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_pr_user_role_user_role`(`user_id` ASC, `role_id` ASC) USING BTREE,
  INDEX `idx_pr_user_role_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_pr_user_role_role_id`(`role_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 67 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户-角色关联表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_volunteer
-- ----------------------------
DROP TABLE IF EXISTS `pr_volunteer`;
CREATE TABLE `pr_volunteer`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '志愿者成员主键',
  `user_id` bigint UNSIGNED NOT NULL COMMENT '用户ID（逻辑关联 pr_user.id）',
  `organization_id` bigint UNSIGNED NOT NULL COMMENT '机构ID（逻辑关联 pr_organization.id）',
  `role_name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '角色名（如宣传/护理）',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0=active,1=left',
  `total_hours` int NOT NULL DEFAULT 0 COMMENT '累计服务时长',
  `joined_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '软删除标记: 0=否, 1=是',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_pr_volunteer_user_org_deleted`(`user_id` ASC, `organization_id` ASC, `is_deleted` ASC) USING BTREE,
  INDEX `idx_pr_volunteer_org_id`(`organization_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '志愿者成员表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for pr_volunteer_application
-- ----------------------------
DROP TABLE IF EXISTS `pr_volunteer_application`;
CREATE TABLE `pr_volunteer_application`  (
  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '志愿者申请主键',
  `user_id` bigint UNSIGNED NOT NULL COMMENT '申请用户ID（逻辑关联 pr_user.id）',
  `organization_id` bigint UNSIGNED NOT NULL COMMENT '机构ID（逻辑关联 pr_organization.id）',
  `reason` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '申请理由',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0=pending,1=approved,2=rejected',
  `apply_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_pr_volunteer_app_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_pr_volunteer_app_org_id`(`organization_id` ASC) USING BTREE,
  INDEX `idx_pr_volunteer_app_status`(`status` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '志愿者申请表' ROW_FORMAT = Dynamic;

SET FOREIGN_KEY_CHECKS = 1;
