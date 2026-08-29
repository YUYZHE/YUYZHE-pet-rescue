ALTER TABLE pr_chat_message
  ADD COLUMN attachment_object_name VARCHAR(500) NULL COMMENT '附件对象名（MinIO objectName）' AFTER content_type,
  ADD COLUMN attachment_name VARCHAR(255) NULL COMMENT '附件原始文件名' AFTER attachment_object_name,
  ADD COLUMN attachment_size BIGINT UNSIGNED NULL COMMENT '附件大小（bytes）' AFTER attachment_name,
  ADD COLUMN attachment_mime_type VARCHAR(120) NULL COMMENT '附件MIME类型' AFTER attachment_size;
