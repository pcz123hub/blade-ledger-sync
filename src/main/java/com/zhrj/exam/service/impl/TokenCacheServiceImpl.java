package com.zhrj.exam.service.impl;

import com.zhrj.exam.config.AuthInfo;
import com.zhrj.exam.service.TokenCacheService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class TokenCacheServiceImpl implements TokenCacheService {

    private static final String ACCESS_KEY = "blade:token:access";
    private static final String REFRESH_KEY = "blade:token:refresh";

    private final StringRedisTemplate redisTemplate;

    public TokenCacheServiceImpl(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void cacheToken(AuthInfo authInfo) {
        // refresh_token 的 TTL 比 access_token 多 1 天，确保 access_token 过期后仍可用 refresh_token 续期
        long ttl = authInfo.getExpiresIn() != null ? authInfo.getExpiresIn() : 3600;
        redisTemplate.opsForValue().set(ACCESS_KEY, authInfo.getAccessToken(), ttl, TimeUnit.SECONDS);
        redisTemplate.opsForValue().set(REFRESH_KEY, authInfo.getRefreshToken(), ttl + 86400, TimeUnit.SECONDS);
    }

    @Override
    public String getAccessToken() {
        return redisTemplate.opsForValue().get(ACCESS_KEY);
    }

    @Override
    public String getRefreshToken() {
        return redisTemplate.opsForValue().get(REFRESH_KEY);
    }

    @Override
    public void clearToken() {
        redisTemplate.delete(ACCESS_KEY);
        redisTemplate.delete(REFRESH_KEY);
    }
}
