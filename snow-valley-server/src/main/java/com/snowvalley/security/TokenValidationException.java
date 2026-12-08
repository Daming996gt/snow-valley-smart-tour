package com.snowvalley.security;

/**
 * 令牌格式、签名、算法或有效期不合法时抛出，由鉴权拦截器转换为 401。
 */
public class TokenValidationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public TokenValidationException(String message) {
        super(message);
    }
}
