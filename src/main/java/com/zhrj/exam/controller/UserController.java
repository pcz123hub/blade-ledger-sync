package com.zhrj.exam.controller;

import com.zhrj.exam.service.BladeApiService;
import com.zhrj.exam.service.TokenCacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequiredArgsConstructor
public class UserController {

    private final BladeApiService bladeApiService;
    private final TokenCacheService tokenCacheService;

    @GetMapping("/user-info")
    public Mono<String> getUserInfo() {
        // token 从 Redis 自动读取，无需客户端传入
        String token = tokenCacheService.getAccessToken();
        if (token == null) {
            return Mono.error(new RuntimeException("请先调用 /login 获取 token"));
        }
        return bladeApiService.getUserInfo(token);
    }
}
