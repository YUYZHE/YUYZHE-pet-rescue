ALTER TABLE pr_donation_campaign
  ADD COLUMN content_html MEDIUMTEXT NULL COMMENT '捐赠项目富文本详情HTML' AFTER description,
  ADD COLUMN cover_image VARCHAR(255) NULL COMMENT '封面图对象名' AFTER content_html,
  ADD COLUMN campaign_type TINYINT NOT NULL DEFAULT 0 COMMENT '项目类型：0=日常救助，1=医疗救助，2=物资救助' AFTER cover_image;

ALTER TABLE pr_donation_record
  ADD COLUMN status TINYINT NOT NULL DEFAULT 1 COMMENT '0=待支付，1=已完成，2=已取消' AFTER transaction_id,
  ADD COLUMN paid_at DATETIME NULL COMMENT '支付完成时间' AFTER donate_at,
  ADD COLUMN anonymous TINYINT NOT NULL DEFAULT 0 COMMENT '是否匿名展示' AFTER paid_at;

ALTER TABLE pr_donation_campaign
  ADD KEY idx_pr_donation_campaign_type_status (campaign_type, status);

ALTER TABLE pr_donation_record
  ADD KEY idx_pr_donation_record_status (status);
