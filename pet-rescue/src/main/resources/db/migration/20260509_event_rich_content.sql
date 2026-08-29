ALTER TABLE pr_event
  MODIFY COLUMN description VARCHAR(500) NULL COMMENT '活动摘要',
  ADD COLUMN content_html MEDIUMTEXT NULL COMMENT '活动富文本正文HTML' AFTER description,
  MODIFY COLUMN cover_image VARCHAR(255) NULL COMMENT '封面图对象名';
