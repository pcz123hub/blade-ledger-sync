package com.zhrj.exam.controller;

import com.zhrj.exam.config.AuthInfo;
import com.zhrj.exam.config.RAuthInfo;
import com.zhrj.exam.service.BladeAuthService;
import com.zhrj.exam.service.TokenCacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequiredArgsConstructor
public class AuthController {

    private final BladeAuthService bladeAuthService;
    private final TokenCacheService tokenCacheService;

    @Value("${blade.admin.tenantId}")
    private String tenantId;

    @Value("${blade.admin.username}")
    private String adminUsername;

    @Value("${blade.admin.password}")
    private String adminPassword;


    @GetMapping("/login")
    public Mono<RAuthInfo> login() {
        // 登录 BladeX 获取 access_token 后立即缓存到 Redis，后续接口直接从 Redis 取
        return bladeAuthService.getToken(tenantId, adminUsername, adminPassword)
                .map(authInfo -> {
                    tokenCacheService.cacheToken(authInfo);
                    return RAuthInfo.ok(authInfo);
                });
    }

    @GetMapping("/debug-token")
    public String debugToken() {
        // 调试接口：查看 Redis 缓存的 token 状态，不调用远程服务
        String token = tokenCacheService.getAccessToken();
        if (token == null) return "token 不存在";
        return "token 存在，长度=" + token.length() + "，前50位=" + token.substring(0, Math.min(50, token.length()));
    }
}
