package com.zhrj.exam.service;

import com.zhrj.exam.config.AuthInfo;
import reactor.core.publisher.Mono;

public interface BladeAuthService {
    /** 异步登录，返回 Mono（WebFlux 上下文使用） */
    Mono<AuthInfo> getToken(String tenantId, String username, String password);
    /** 刷新令牌 */
    Mono<AuthInfo> refreshToken(String tenantId, String refreshToken);
    /** 同步阻塞版登录（定时任务等非 WebFlux 上下文使用） */
    AuthInfo getTokenBlock(String tenantId, String username, String password);
}
