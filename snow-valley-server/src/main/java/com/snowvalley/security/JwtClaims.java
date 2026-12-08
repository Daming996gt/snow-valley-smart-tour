package com.snowvalley.security;

/**
 * 已通过签名与有效期校验的令牌声明。
 * tokenVersion 与管理员当前版本比对，资料、角色、状态或密码变更后旧令牌立即失效。
 */
public record JwtClaims(String type, long subjectId, String role, int tokenVersion) {
}
