package com.zhrj.exam.config;

import lombok.Data;

/**
 * BladeX 认证成功后的 token 实体，对应 /blade-auth/token 响应内层 data 字段
 */
@Data
public class AuthInfo {
    private String accessToken;
    private String tokenType;
    private String refreshToken;
    private Long userId;
    private String tenantId;
    private String oauthId;
    private String avatar;
    private String authority;
    private String userName;
    private String account;
    private Long expiresIn;
    private String license;
}