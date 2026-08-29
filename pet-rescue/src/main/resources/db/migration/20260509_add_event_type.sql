ALTER TABLE pr_event
  ADD COLUMN event_type TINYINT NOT NULL DEFAULT 0 COMMENT '活动类型：0=普通公益，1=志愿服务，2=领养宣传' AFTER location;
