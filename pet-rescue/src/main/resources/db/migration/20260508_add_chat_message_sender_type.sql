-- 聊天消息增加发送身份，解决同一账号同时作为用户和机构管理员时无法区分消息方向的问题。
ALTER TABLE pr_chat_message
  ADD COLUMN sender_type VARCHAR(20) NOT NULL DEFAULT 'user' COMMENT '发送身份: user=用户,org_admin=机构管理员'
  AFTER sender_id;
