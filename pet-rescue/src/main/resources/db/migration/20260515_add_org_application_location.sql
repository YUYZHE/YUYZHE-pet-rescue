ALTER TABLE pr_organization_application
  ADD COLUMN latitude DECIMAL(10,7) NULL COMMENT '机构纬度' AFTER address,
  ADD COLUMN longitude DECIMAL(10,7) NULL COMMENT '机构经度' AFTER latitude;
