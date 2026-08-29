ALTER TABLE pr_organization_admin
  ADD COLUMN role_type VARCHAR(20) NOT NULL DEFAULT 'owner' COMMENT '机构人员角色：owner=创建人，admin=管理员，staff=普通员工' AFTER user_id;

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
