-- 管理员令牌版本：资料、角色、状态或密码变更后递增，
-- 使该账号此前签发的 JWT 立即失效。与停用、角色变更统一走同一校验。
ALTER TABLE sys_admin
    ADD COLUMN token_version INT NOT NULL DEFAULT 0 COMMENT '令牌版本，资料变更后递增';
