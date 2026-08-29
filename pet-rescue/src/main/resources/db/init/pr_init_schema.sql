-- ====================================================================================================
-- Pet Rescue - Database Bootstrap Script (No Physical FK Version)
-- 适用版本: MySQL 8.0+
--
-- 设计原则:
-- 1) 每张表都有独立主键 id（BIGINT UNSIGNED AUTO_INCREMENT）
-- 2) 不使用物理外键约束（FK）
-- 3) 通过唯一约束 + 普通索引 + 业务代码校验维护数据一致性
--
-- 说明:
-- - 本脚本可重复执行（幂等）
-- - 初始化数据使用 ON DUPLICATE KEY UPDATE
-- ====================================================================================================

SET NAMES utf8mb4;

-- ----------------------------------------------------------------------------------------------------
-- 用户与权限模块（RBAC）
-- ----------------------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pr_user (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '用户主键',
  username VARCHAR(50) NOT NULL COMMENT '登录用户名（唯一）',
  password_hash VARCHAR(255) NOT NULL COMMENT '密码哈希（禁止明文）',
  password_set TINYINT NOT NULL DEFAULT 1 COMMENT '是否已设置登录密码: 0=否,1=是',
  phone VARCHAR(20) NULL COMMENT '手机号（唯一，可空）',
  phone_verified TINYINT NOT NULL DEFAULT 0 COMMENT '手机号是否已验证: 0=否,1=是',
  email VARCHAR(100) NULL COMMENT '邮箱（唯一，可空）',
  email_verified TINYINT NOT NULL DEFAULT 0 COMMENT '邮箱是否已验证: 0=否,1=是',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '0=disabled,1=active,2=locked',
  registered_from VARCHAR(20) NULL COMMENT '注册来源',
  agreement_version VARCHAR(30) NULL COMMENT '注册时同意的协议版本',
  last_login_at DATETIME NULL COMMENT '最后登录时间',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记: 0=否,1=是',
  UNIQUE KEY uk_pr_user_username_deleted (username, is_deleted),
  UNIQUE KEY uk_pr_user_phone_deleted (phone, is_deleted),
  UNIQUE KEY uk_pr_user_email_deleted (email, is_deleted),
  KEY idx_pr_user_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户主表';

CREATE TABLE IF NOT EXISTS pr_user_profile (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '画像主键',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID（逻辑关联 pr_user.id）',
  real_name VARCHAR(50) NULL COMMENT '真实姓名',
  avatar VARCHAR(255) NULL COMMENT '用户头像（存objectName）',
  gender CHAR(1) NULL COMMENT '性别: M/F/O',
  birth_date DATE NULL COMMENT '出生日期',
  occupation VARCHAR(50) NULL COMMENT '职业',
  province VARCHAR(50) NULL COMMENT '省份',
  city VARCHAR(50) NULL COMMENT '城市',
  address VARCHAR(255) NULL COMMENT '详细地址',
  preferred_species VARCHAR(20) NULL COMMENT '偏好物种: cat/dog/any',
  preferred_size VARCHAR(20) NULL COMMENT '偏好体型: small/medium/large/any',
  activity_level TINYINT NULL COMMENT '用户活动量: 1=低,2=中,3=高',
  pet_experience_level TINYINT NULL COMMENT '养宠经验: 0=无,1=少量,2=丰富',
  housing_type TINYINT NULL COMMENT '住房类型: 1=公寓,2=住宅,3=带院',
  care_time_level TINYINT NULL COMMENT '每日照护时间: 1=少,2=中,3=多',
  home_size VARCHAR(20) NULL COMMENT '住房面积/户型',
  pet_experience VARCHAR(50) NULL COMMENT '养宠经验',
  daily_activity VARCHAR(50) NULL COMMENT '日常活动量',
  has_children TINYINT NOT NULL DEFAULT 0 COMMENT '家庭中是否有儿童',
  has_elderly TINYINT NOT NULL DEFAULT 0 COMMENT '家庭中是否有老人',
  hobbies VARCHAR(200) NULL COMMENT '兴趣爱好（逗号分隔）',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记',
  UNIQUE KEY uk_pr_user_profile_user_id_deleted (user_id, is_deleted),
  KEY idx_pr_user_profile_city (city)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户画像扩展信息表';

CREATE TABLE IF NOT EXISTS pr_role (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '角色主键',
  code VARCHAR(50) NOT NULL COMMENT '角色编码（唯一）',
  name VARCHAR(50) NOT NULL COMMENT '角色名称',
  description VARCHAR(200) NULL COMMENT '角色描述',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记',
  UNIQUE KEY uk_pr_role_code_deleted (code, is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色字典表';

CREATE TABLE IF NOT EXISTS pr_permission (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '权限主键',
  code VARCHAR(100) NOT NULL COMMENT '权限编码（唯一）',
  name VARCHAR(100) NOT NULL COMMENT '权限名称',
  description VARCHAR(200) NULL COMMENT '权限描述',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记',
  UNIQUE KEY uk_pr_permission_code_deleted (code, is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限字典表';

CREATE TABLE IF NOT EXISTS pr_user_role (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '关联主键',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID（逻辑关联 pr_user.id）',
  role_id BIGINT UNSIGNED NOT NULL COMMENT '角色ID（逻辑关联 pr_role.id）',
  assigned_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '分配时间',
  UNIQUE KEY uk_pr_user_role_user_role (user_id, role_id),
  KEY idx_pr_user_role_user_id (user_id),
  KEY idx_pr_user_role_role_id (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户-角色关联表';

CREATE TABLE IF NOT EXISTS pr_role_permission (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '关联主键',
  role_id BIGINT UNSIGNED NOT NULL COMMENT '角色ID（逻辑关联 pr_role.id）',
  permission_id BIGINT UNSIGNED NOT NULL COMMENT '权限ID（逻辑关联 pr_permission.id）',
  granted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
  UNIQUE KEY uk_pr_role_permission_role_perm (role_id, permission_id),
  KEY idx_pr_role_permission_role_id (role_id),
  KEY idx_pr_role_permission_perm_id (permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色-权限关联表';

-- ----------------------------------------------------------------------------------------------------
-- 机构与动物模块
-- ----------------------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pr_organization (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '机构主键',
  name VARCHAR(100) NOT NULL COMMENT '机构名称（唯一）',
  type VARCHAR(30) NULL COMMENT '机构类型',
  license_code VARCHAR(50) NULL COMMENT '机构资质编号（唯一，可空）',
  contact_name VARCHAR(50) NULL COMMENT '联系人',
  contact_phone VARCHAR(20) NULL COMMENT '联系电话',
  contact_email VARCHAR(100) NULL COMMENT '联系邮箱',
  province VARCHAR(50) NULL COMMENT '省份',
  city VARCHAR(50) NULL COMMENT '城市',
  address VARCHAR(255) NULL COMMENT '详细地址',
  latitude DECIMAL(10,7) NULL COMMENT '机构纬度，用于附近推荐和距离排序',
  longitude DECIMAL(10,7) NULL COMMENT '机构经度，用于附近推荐和距离排序',
  introduction TEXT NULL COMMENT '机构简介',
  status TINYINT NOT NULL DEFAULT 0 COMMENT '0=pending,1=active,2=disabled',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记',
  UNIQUE KEY uk_pr_organization_name_deleted (name, is_deleted),
  UNIQUE KEY uk_pr_organization_license_deleted (license_code, is_deleted),
  KEY idx_pr_organization_status (status),
  KEY idx_pr_organization_city_status (city, status),
  KEY idx_pr_organization_geo (latitude, longitude)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='救助机构信息表';

CREATE TABLE IF NOT EXISTS pr_organization_admin (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '机构管理员关联主键',
  organization_id BIGINT UNSIGNED NOT NULL COMMENT '机构ID（逻辑关联 pr_organization.id）',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '管理员用户ID（逻辑关联 pr_user.id）',
  role_type VARCHAR(20) NOT NULL DEFAULT 'owner' COMMENT '机构人员角色：owner=创建人，admin=管理员，staff=普通员工',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 0=disabled,1=active',
  assigned_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '分配时间',
  UNIQUE KEY uk_pr_org_admin_org_user (organization_id, user_id),
  KEY idx_pr_org_admin_user_status (user_id, status),
  KEY idx_pr_org_admin_org_status (organization_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='机构管理员关联表';

CREATE TABLE IF NOT EXISTS pr_organization_application (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '机构入驻申请主键',
  applicant_user_id BIGINT UNSIGNED NOT NULL COMMENT '申请人用户ID（逻辑关联 pr_user.id）',
  application_type VARCHAR(20) NOT NULL COMMENT '申请类型：new_org=新建机构，bind_existing=绑定已有机构',
  target_organization_id BIGINT UNSIGNED NULL COMMENT '目标机构ID，绑定已有机构时填写',
  organization_name VARCHAR(100) NOT NULL COMMENT '申请机构名称',
  organization_type VARCHAR(30) NULL COMMENT '机构类型',
  license_code VARCHAR(50) NULL COMMENT '机构资质编号',
  contact_name VARCHAR(50) NULL COMMENT '联系人',
  contact_phone VARCHAR(20) NULL COMMENT '联系电话',
  contact_email VARCHAR(100) NULL COMMENT '联系邮箱',
  province VARCHAR(50) NULL COMMENT '省份',
  city VARCHAR(50) NULL COMMENT '城市',
  address VARCHAR(255) NULL COMMENT '详细地址',
  latitude DECIMAL(10,7) NULL COMMENT '机构纬度',
  longitude DECIMAL(10,7) NULL COMMENT '机构经度',
  introduction TEXT NULL COMMENT '机构简介',
  proof_files TEXT NULL COMMENT '资质材料URL，JSON数组',
  reason VARCHAR(500) NULL COMMENT '申请说明',
  status TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0=待审核，1=已通过，2=已拒绝',
  review_remark VARCHAR(500) NULL COMMENT '审核备注',
  reviewer_user_id BIGINT UNSIGNED NULL COMMENT '审核人用户ID',
  reviewed_at DATETIME NULL COMMENT '审核时间',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  KEY idx_pr_org_application_applicant_status (applicant_user_id, status),
  KEY idx_pr_org_application_status_created (status, created_at),
  KEY idx_pr_org_application_target (target_organization_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='机构入驻申请表';

CREATE TABLE IF NOT EXISTS pr_personality_type (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '性格类型主键',
  name VARCHAR(50) NOT NULL COMMENT '性格类型名称（唯一）',
  description VARCHAR(200) NULL COMMENT '性格类型说明',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记',
  UNIQUE KEY uk_pr_personality_type_name_deleted (name, is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物性格类型字典表';

CREATE TABLE IF NOT EXISTS pr_animal (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '动物主键',
  organization_id BIGINT UNSIGNED NOT NULL COMMENT '所属机构ID（逻辑关联 pr_organization.id）',
  name VARCHAR(50) NOT NULL COMMENT '动物名称',
  species VARCHAR(30) NOT NULL COMMENT '物种（猫/狗等）',
  breed VARCHAR(50) NULL COMMENT '品种',
  gender CHAR(1) NULL COMMENT '性别: M/F',
  birth_date DATE NULL COMMENT '出生日期（或估算）',
  color VARCHAR(50) NULL COMMENT '毛色',
  weight_kg DECIMAL(6,2) NULL COMMENT '体重kg',
  size VARCHAR(20) NULL COMMENT '体型（小/中/大）',
  personality_type_id BIGINT UNSIGNED NULL COMMENT '性格类型ID（逻辑关联 pr_personality_type.id）',
  health_status VARCHAR(50) NULL COMMENT '健康状态',
  sterilized TINYINT NOT NULL DEFAULT 0 COMMENT '是否绝育: 0=否,1=是',
  vaccination_status VARCHAR(50) NULL COMMENT '疫苗状态',
  activity_level TINYINT NULL COMMENT '宠物活跃度: 1=低,2=中,3=高',
  care_difficulty TINYINT NULL COMMENT '照护难度: 1=低,2=中,3=高',
  good_with_children TINYINT NOT NULL DEFAULT 0 COMMENT '是否适合有儿童家庭: 0=未知/否,1=是',
  good_with_elderly TINYINT NOT NULL DEFAULT 0 COMMENT '是否适合有老人家庭: 0=未知/否,1=是',
  need_company_level TINYINT NULL COMMENT '陪伴需求: 1=低,2=中,3=高',
  rescue_date DATE NULL COMMENT '救助日期',
  intake_reason VARCHAR(100) NULL COMMENT '收容原因',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '0=draft,1=adoptable,2=reserved,3=trial,4=adopted,5=offline',
  view_count INT NOT NULL DEFAULT 0 COMMENT '详情浏览次数',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记',
  KEY idx_pr_animal_status (status),
  KEY idx_pr_animal_species (species),
  KEY idx_pr_animal_org_id (organization_id),
  KEY idx_pr_animal_org_status_updated (organization_id, status, updated_at),
  KEY idx_pr_animal_personality_id (personality_type_id),
  KEY idx_pr_animal_reco_filter (status, is_deleted, species, size, activity_level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动物档案主表';

CREATE TABLE IF NOT EXISTS pr_animal_health_record (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '健康记录主键',
  animal_id BIGINT UNSIGNED NOT NULL COMMENT '动物ID（逻辑关联 pr_animal.id）',
  examination_date DATE NULL COMMENT '检查日期',
  veterinarian VARCHAR(50) NULL COMMENT '兽医姓名',
  weight_kg DECIMAL(6,2) NULL COMMENT '检查时体重kg',
  health_details TEXT NULL COMMENT '健康详情',
  vaccines_administered VARCHAR(200) NULL COMMENT '已接种疫苗',
  surgery_details TEXT NULL COMMENT '手术信息',
  remark VARCHAR(200) NULL COMMENT '备注',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  KEY idx_pr_animal_health_animal_id (animal_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动物健康记录表';

CREATE TABLE IF NOT EXISTS pr_animal_media (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '媒体主键',
  animal_id BIGINT UNSIGNED NOT NULL COMMENT '动物ID（逻辑关联 pr_animal.id）',
  media_name VARCHAR(255) NOT NULL COMMENT '媒体对象名（MinIO objectName）',
  media_type VARCHAR(20) NOT NULL COMMENT '媒体类型: image/video',
  description VARCHAR(100) NULL COMMENT '媒体描述',
  is_cover TINYINT NOT NULL DEFAULT 0 COMMENT '是否封面: 0=否,1=是',
  uploaded_by BIGINT UNSIGNED NULL COMMENT '上传人用户ID（逻辑关联 pr_user.id）',
  uploaded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  KEY idx_pr_animal_media_animal_id (animal_id),
  KEY idx_pr_animal_media_cover (animal_id, is_cover, media_type),
  KEY idx_pr_animal_media_upload_user (uploaded_by)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动物图片和视频表';

-- ----------------------------------------------------------------------------------------------------
-- 领养流程模块
-- ----------------------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pr_adoption_application (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '领养申请主键',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '申请人ID（逻辑关联 pr_user.id）',
  animal_id BIGINT UNSIGNED NOT NULL COMMENT '目标动物ID（逻辑关联 pr_animal.id）',
  organization_id BIGINT UNSIGNED NOT NULL COMMENT '机构ID（逻辑关联 pr_organization.id）',
  match_score DECIMAL(5,4) NOT NULL DEFAULT 0 COMMENT '匹配分数(0~1)',
  current_status TINYINT NOT NULL DEFAULT 0 COMMENT '0=pending_review,1=scheduled,2=interview,3=trial,4=pending_confirm,5=approved,6=rejected,7=cancelled',
  apply_note VARCHAR(300) NULL COMMENT '申请备注',
  apply_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  KEY idx_pr_adoption_app_user_id (user_id),
  KEY idx_pr_adoption_app_animal_id (animal_id),
  KEY idx_pr_adoption_app_org_id (organization_id),
  KEY idx_pr_adoption_app_status (current_status),
  KEY idx_pr_adoption_app_user_animal_status (user_id, animal_id, current_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='领养申请表（当前状态）';

CREATE TABLE IF NOT EXISTS pr_adoption_history (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '历史记录主键',
  application_id BIGINT UNSIGNED NOT NULL COMMENT '申请ID（逻辑关联 pr_adoption_application.id）',
  from_status TINYINT NULL COMMENT '原状态',
  to_status TINYINT NOT NULL COMMENT '新状态',
  operator_id BIGINT UNSIGNED NULL COMMENT '操作人ID（逻辑关联 pr_user.id）',
  operation_note VARCHAR(200) NULL COMMENT '操作备注',
  operation_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  KEY idx_pr_adoption_history_app_id (application_id),
  KEY idx_pr_adoption_history_operator_id (operator_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='领养状态流转历史表';

CREATE TABLE IF NOT EXISTS pr_adoption_trial (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '试养记录主键',
  application_id BIGINT UNSIGNED NOT NULL COMMENT '申请ID（逻辑关联 pr_adoption_application.id）',
  start_at DATETIME NOT NULL COMMENT '试养开始时间',
  end_at DATETIME NOT NULL COMMENT '试养结束时间',
  status TINYINT NOT NULL DEFAULT 0 COMMENT '0=ongoing,1=completed,2=terminated',
  evaluation VARCHAR(200) NULL COMMENT '管理员评价',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  UNIQUE KEY uk_pr_adoption_trial_application_id (application_id),
  KEY idx_pr_adoption_trial_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试养记录表';

CREATE TABLE IF NOT EXISTS pr_adoption_agreement (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '协议主键',
  application_id BIGINT UNSIGNED NOT NULL COMMENT '申请ID（逻辑关联 pr_adoption_application.id）',
  agreement_type TINYINT NOT NULL COMMENT '0=trial,1=formal',
  file_url VARCHAR(255) NOT NULL COMMENT '协议文件URL',
  user_signature VARCHAR(255) NULL COMMENT '领养人签名',
  organization_signature VARCHAR(255) NULL COMMENT '机构签名',
  sign_status TINYINT NOT NULL DEFAULT 0 COMMENT '0=draft,1=signed',
  signed_at DATETIME NULL COMMENT '签署时间（未签署可为空）',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  KEY idx_pr_adoption_agreement_app_id (application_id),
  KEY idx_pr_adoption_agreement_sign_status (sign_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='领养协议表';

CREATE TABLE IF NOT EXISTS pr_adoption_checkin (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '回访主键',
  application_id BIGINT UNSIGNED NOT NULL COMMENT '申请ID（逻辑关联 pr_adoption_application.id）',
  check_at DATETIME NOT NULL COMMENT '打卡时间',
  content_text VARCHAR(500) NULL COMMENT '文本内容',
  photo_url TEXT NULL COMMENT '照片URL；多图时存储JSON数组',
  video_url TEXT NULL COMMENT '视频URL；多视频时存储JSON数组',
  rating TINYINT NULL COMMENT '评分(1~5)',
  remark VARCHAR(200) NULL COMMENT '备注',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  KEY idx_pr_adoption_checkin_app_id (application_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='领养回访打卡表';

CREATE TABLE IF NOT EXISTS pr_recommendation_result (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '推荐记录主键',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID（逻辑关联 pr_user.id）',
  animal_id BIGINT UNSIGNED NOT NULL COMMENT '动物ID（逻辑关联 pr_animal.id）',
  score DECIMAL(5,4) NOT NULL COMMENT '推荐分数(0~1)',
  algorithm_version VARCHAR(50) NOT NULL COMMENT '算法版本',
  computed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '计算时间',
  reason VARCHAR(500) NULL COMMENT '推荐理由摘要',
  score_detail JSON NULL COMMENT '分项得分明细',
  UNIQUE KEY uk_pr_recommendation_user_animal_alg (user_id, animal_id, algorithm_version),
  KEY idx_pr_recommendation_user_id (user_id),
  KEY idx_pr_recommendation_animal_id (animal_id),
  KEY idx_pr_recommendation_user_alg_score (user_id, algorithm_version, score DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='推荐结果缓存表';

CREATE TABLE IF NOT EXISTS pr_user_animal_interaction (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '用户-宠物行为主键',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID（逻辑关联 pr_user.id）',
  animal_id BIGINT UNSIGNED NOT NULL COMMENT '宠物ID（逻辑关联 pr_animal.id）',
  action_type VARCHAR(30) NOT NULL COMMENT '行为类型: view/favorite/apply/skip/share',
  weight DECIMAL(5,2) NOT NULL DEFAULT 1 COMMENT '行为权重',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '行为时间',
  UNIQUE KEY uk_pr_uai_user_animal_action (user_id, animal_id, action_type),
  KEY idx_pr_uai_user_id (user_id),
  KEY idx_pr_uai_animal_id (animal_id),
  KEY idx_pr_uai_user_animal (user_id, animal_id),
  KEY idx_pr_uai_action_type (action_type),
  KEY idx_pr_uai_user_created_at (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户-宠物交互行为表';

-- ----------------------------------------------------------------------------------------------------
-- 消息与通知模块
-- ----------------------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pr_chat_session (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '会话主键',
  session_type TINYINT NOT NULL COMMENT '0=private,1=group',
  session_name VARCHAR(50) NULL COMMENT '会话名称',
  business_type VARCHAR(30) NOT NULL DEFAULT 'general' COMMENT '业务类型: general/animal_consultation',
  animal_id BIGINT UNSIGNED NULL COMMENT '咨询关联动物ID（逻辑关联 pr_animal.id）',
  organization_id BIGINT UNSIGNED NULL COMMENT '咨询关联机构ID（逻辑关联 pr_organization.id）',
  created_by BIGINT UNSIGNED NULL COMMENT '创建人ID（逻辑关联 pr_user.id）',
  last_message_id BIGINT UNSIGNED NULL COMMENT '最后一条消息ID（逻辑关联 pr_chat_message.id）',
  last_message_preview VARCHAR(200) NULL COMMENT '最后消息摘要',
  last_message_at DATETIME NULL COMMENT '最后消息时间',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 0=closed,1=active',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  KEY idx_pr_chat_session_creator (created_by),
  KEY idx_pr_chat_session_business (business_type, animal_id, organization_id),
  KEY idx_pr_chat_session_org_last (organization_id, last_message_at),
  KEY idx_pr_chat_session_last_message_at (last_message_at),
  UNIQUE KEY uk_pr_chat_consultation_creator_animal_org (business_type, created_by, animal_id, organization_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天会话表';

CREATE TABLE IF NOT EXISTS pr_chat_participant (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '参与关系主键',
  session_id BIGINT UNSIGNED NOT NULL COMMENT '会话ID（逻辑关联 pr_chat_session.id）',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID（逻辑关联 pr_user.id）',
  join_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
  last_read_at DATETIME NULL COMMENT '最后已读时间',
  UNIQUE KEY uk_pr_chat_participant_session_user (session_id, user_id),
  KEY idx_pr_chat_participant_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天参与者表';

CREATE TABLE IF NOT EXISTS pr_chat_message (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '消息主键',
  session_id BIGINT UNSIGNED NOT NULL COMMENT '会话ID（逻辑关联 pr_chat_session.id）',
  sender_id BIGINT UNSIGNED NOT NULL COMMENT '发送者ID（逻辑关联 pr_user.id）',
  sender_type VARCHAR(20) NOT NULL DEFAULT 'user' COMMENT '发送身份: user=用户,org_admin=机构管理员',
  content TEXT NULL COMMENT '消息内容',
  content_type VARCHAR(20) NOT NULL COMMENT 'text/image/file/video',
  attachment_object_name VARCHAR(500) NULL COMMENT '附件对象名（MinIO objectName）',
  attachment_name VARCHAR(255) NULL COMMENT '附件原始文件名',
  attachment_size BIGINT UNSIGNED NULL COMMENT '附件大小（bytes）',
  attachment_mime_type VARCHAR(120) NULL COMMENT '附件MIME类型',
  send_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
  KEY idx_pr_chat_message_session_id (session_id),
  KEY idx_pr_chat_message_sender_id (sender_id),
  KEY idx_pr_chat_message_send_at (send_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天消息表';

CREATE TABLE IF NOT EXISTS pr_chat_message_read (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '已读回执主键',
  message_id BIGINT UNSIGNED NOT NULL COMMENT '消息ID（逻辑关联 pr_chat_message.id）',
  reader_id BIGINT UNSIGNED NOT NULL COMMENT '阅读人ID（逻辑关联 pr_user.id）',
  read_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '阅读时间',
  UNIQUE KEY uk_pr_chat_message_read_msg_reader (message_id, reader_id),
  KEY idx_pr_chat_message_read_reader_id (reader_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息已读回执表';

CREATE TABLE IF NOT EXISTS pr_notification (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '通知主键',
  recipient_id BIGINT UNSIGNED NOT NULL COMMENT '接收用户ID（逻辑关联 pr_user.id）',
  title VARCHAR(100) NOT NULL COMMENT '通知标题',
  content VARCHAR(500) NOT NULL COMMENT '通知内容',
  type TINYINT NOT NULL COMMENT '0=system,1=adoption,2=event,3=donation',
  reference_id BIGINT UNSIGNED NULL COMMENT '业务对象ID（逻辑关联）',
  status TINYINT NOT NULL DEFAULT 0 COMMENT '0=unread,1=read',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  read_at DATETIME NULL COMMENT '已读时间',
  KEY idx_pr_notification_recipient_status (recipient_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统通知表';

-- ----------------------------------------------------------------------------------------------------
-- 志愿者、活动、捐赠模块
-- ----------------------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS pr_volunteer_application (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '志愿者申请主键',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '申请用户ID（逻辑关联 pr_user.id）',
  organization_id BIGINT UNSIGNED NOT NULL COMMENT '机构ID（逻辑关联 pr_organization.id）',
  reason VARCHAR(200) NULL COMMENT '申请理由',
  status TINYINT NOT NULL DEFAULT 0 COMMENT '0=pending,1=approved,2=rejected',
  apply_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  KEY idx_pr_volunteer_app_user_id (user_id),
  KEY idx_pr_volunteer_app_org_id (organization_id),
  KEY idx_pr_volunteer_app_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='志愿者申请表';

CREATE TABLE IF NOT EXISTS pr_volunteer (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '志愿者成员主键',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID（逻辑关联 pr_user.id）',
  organization_id BIGINT UNSIGNED NOT NULL COMMENT '机构ID（逻辑关联 pr_organization.id）',
  role_name VARCHAR(30) NULL COMMENT '角色名（如宣传/护理）',
  status TINYINT NOT NULL DEFAULT 0 COMMENT '0=active,1=left',
  total_hours INT NOT NULL DEFAULT 0 COMMENT '累计服务时长',
  joined_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记',
  UNIQUE KEY uk_pr_volunteer_user_org_deleted (user_id, organization_id, is_deleted),
  KEY idx_pr_volunteer_org_id (organization_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='志愿者成员表';

CREATE TABLE IF NOT EXISTS pr_event (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '活动主键',
  organization_id BIGINT UNSIGNED NOT NULL COMMENT '机构ID（逻辑关联 pr_organization.id）',
  title VARCHAR(100) NOT NULL COMMENT '活动标题',
  description VARCHAR(500) NULL COMMENT '活动摘要',
  content_html MEDIUMTEXT NULL COMMENT '活动富文本正文HTML',
  cover_image VARCHAR(255) NULL COMMENT '封面图对象名',
  location VARCHAR(100) NULL COMMENT '活动地点',
  event_type TINYINT NOT NULL DEFAULT 0 COMMENT '活动类型：0=普通公益，1=志愿服务，2=领养宣传',
  start_at DATETIME NOT NULL COMMENT '开始时间',
  end_at DATETIME NOT NULL COMMENT '结束时间',
  volunteers_needed INT NOT NULL DEFAULT 0 COMMENT '所需志愿者数量',
  donation_goal DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '筹款目标',
  status TINYINT NOT NULL DEFAULT 0 COMMENT '0=pending,1=ongoing,2=finished,3=cancelled',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记',
  KEY idx_pr_event_org_status (organization_id, status),
  KEY idx_pr_event_start_at (start_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公益活动表';

CREATE TABLE IF NOT EXISTS pr_event_participant (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '参与记录主键',
  event_id BIGINT UNSIGNED NOT NULL COMMENT '活动ID（逻辑关联 pr_event.id）',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID（逻辑关联 pr_user.id）',
  role_name VARCHAR(20) NOT NULL COMMENT '参与角色 volunteer/donor/attendee',
  status TINYINT NOT NULL DEFAULT 0 COMMENT '0=applied,1=approved,2=rejected,3=attended',
  joined_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '报名时间',
  remark VARCHAR(200) NULL COMMENT '备注',
  UNIQUE KEY uk_pr_event_participant_event_user (event_id, user_id),
  KEY idx_pr_event_participant_user_id (user_id),
  KEY idx_pr_event_participant_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动参与者关联表';

CREATE TABLE IF NOT EXISTS pr_donation_campaign (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '捐赠项目主键',
    organization_id BIGINT UNSIGNED NOT NULL COMMENT '机构ID（逻辑关联 pr_organization.id）',
    title VARCHAR(100) NOT NULL COMMENT '项目标题',
    description TEXT NULL COMMENT '项目描述',
    content_html MEDIUMTEXT NULL COMMENT '捐赠项目富文本详情HTML',
    cover_image VARCHAR(255) NULL COMMENT '封面图对象名',
    campaign_type TINYINT NOT NULL DEFAULT 0 COMMENT '项目类型：0=日常救助，1=医疗救助，2=物资救助',
    start_at DATETIME NOT NULL COMMENT '开始时间',
  end_at DATETIME NOT NULL COMMENT '结束时间',
  target_amount DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '目标金额',
  raised_amount DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '已筹金额',
  status TINYINT NOT NULL DEFAULT 0 COMMENT '0=ongoing,1=completed,2=closed',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '软删除标记',
    KEY idx_pr_donation_campaign_org_status (organization_id, status),
    KEY idx_pr_donation_campaign_type_status (campaign_type, status)
  ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='捐赠项目表';

CREATE TABLE IF NOT EXISTS pr_donation_record (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '捐赠记录主键',
  campaign_id BIGINT UNSIGNED NOT NULL COMMENT '项目ID（逻辑关联 pr_donation_campaign.id）',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID（逻辑关联 pr_user.id）',
    amount DECIMAL(12,2) NOT NULL COMMENT '捐赠金额',
    payment_method VARCHAR(20) NOT NULL COMMENT '支付方式',
    transaction_id VARCHAR(100) NULL COMMENT '三方流水号',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '0=待支付，1=已完成，2=已取消',
    donate_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '捐赠时间',
    paid_at DATETIME NULL COMMENT '支付完成时间',
    anonymous TINYINT NOT NULL DEFAULT 0 COMMENT '是否匿名展示',
    remark VARCHAR(200) NULL COMMENT '备注',
    KEY idx_pr_donation_record_campaign_id (campaign_id),
    KEY idx_pr_donation_record_user_id (user_id),
    KEY idx_pr_donation_record_donate_at (donate_at),
    KEY idx_pr_donation_record_status (status)
  ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='捐赠流水记录表';

-- ----------------------------------------------------------------------------------------------------
-- 基础初始化数据（可重复执行）
-- ----------------------------------------------------------------------------------------------------
INSERT INTO pr_role (code, name, description)
VALUES
  ('platform_admin', '平台管理员', '拥有系统全局管理权限'),
  ('org_admin', '机构管理员', '管理本机构的动物、领养和活动'),
  ('adopter', '领养用户', '可浏览动物并发起领养申请'),
  ('volunteer', '志愿者', '可参与机构活动和协作任务')
ON DUPLICATE KEY UPDATE
  name = VALUES(name),
  description = VALUES(description),
  updated_at = CURRENT_TIMESTAMP;

INSERT INTO pr_permission (code, name, description)
VALUES
  ('user:manage', '用户管理', '管理用户和账号状态'),
  ('animal:read', '动物查看', '查看动物档案和列表'),
  ('animal:manage', '动物管理', '维护动物档案、健康、媒体'),
  ('adoption:review', '领养审核', '审核领养申请并推进状态流转'),
  ('event:manage', '活动管理', '发布和管理活动'),
  ('donation:manage', '捐赠管理', '管理捐赠项目和记录'),
  ('notification:send', '通知发送', '发送系统通知与业务提醒')
ON DUPLICATE KEY UPDATE
  name = VALUES(name),
  description = VALUES(description),
  updated_at = CURRENT_TIMESTAMP;

-- platform_admin: 全量权限
INSERT INTO pr_role_permission (role_id, permission_id, granted_at)
SELECT r.id, p.id, CURRENT_TIMESTAMP
FROM pr_role r
JOIN pr_permission p
WHERE r.code = 'platform_admin'
ON DUPLICATE KEY UPDATE granted_at = VALUES(granted_at);

-- org_admin: 业务管理权限（不含 user:manage）
INSERT INTO pr_role_permission (role_id, permission_id, granted_at)
SELECT r.id, p.id, CURRENT_TIMESTAMP
FROM pr_role r
JOIN pr_permission p
WHERE r.code = 'org_admin'
  AND p.code IN ('animal:read', 'animal:manage', 'adoption:review', 'event:manage', 'donation:manage', 'notification:send')
ON DUPLICATE KEY UPDATE granted_at = VALUES(granted_at);

-- adopter: 浏览动物 + 通知
INSERT INTO pr_role_permission (role_id, permission_id, granted_at)
SELECT r.id, p.id, CURRENT_TIMESTAMP
FROM pr_role r
JOIN pr_permission p
WHERE r.code = 'adopter'
  AND p.code IN ('animal:read', 'notification:send')
ON DUPLICATE KEY UPDATE granted_at = VALUES(granted_at);

-- volunteer: 浏览动物 + 通知
INSERT INTO pr_role_permission (role_id, permission_id, granted_at)
SELECT r.id, p.id, CURRENT_TIMESTAMP
FROM pr_role r
JOIN pr_permission p
WHERE r.code = 'volunteer'
  AND p.code IN ('animal:read', 'notification:send')
ON DUPLICATE KEY UPDATE granted_at = VALUES(granted_at);

INSERT INTO pr_personality_type (name, description)
VALUES
  ('excitable-sensitive', '兴奋敏感型，互动意愿高，对环境变化敏感'),
  ('anxious', '焦虑型，需要更稳定、耐心的照护环境'),
  ('calm-friendly', '温和友好型，适配多数家庭场景'),
  ('independent', '独立型，陪伴需求相对较低'),
  ('guard-alert', '警觉守护型，对陌生环境反应更强')
ON DUPLICATE KEY UPDATE
  description = VALUES(description);

-- 可选: 初始化平台管理员账号（建议通过后端安全接口创建）
-- INSERT INTO pr_user (username, password_hash, email, status)
-- VALUES ('admin', '<replace-with-bcrypt-hash>', 'admin@example.com', 1);
