package com.zhrj.exam.service;

import com.zhrj.exam.config.AuthInfo;

public interface TokenCacheService {
    /** 缓存 token 到 Redis，access_token 按 expires_in 过期，refresh_token 多保留 1 天 */
    void cacheToken(AuthInfo authInfo);
    String getAccessToken();
    String getRefreshToken();
    void clearToken();
}
