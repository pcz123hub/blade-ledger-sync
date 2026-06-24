package com.zhrj.exam.controller;

import com.zhrj.exam.dto.RegionQueryDTO;
import com.zhrj.exam.service.BladeApiService;
import com.zhrj.exam.service.TokenCacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequiredArgsConstructor
public class RegionController {

    private final BladeApiService bladeApiService;
    private final TokenCacheService tokenCacheService;

    @GetMapping("/region/list")
    public Mono<String> getRegionList(@ModelAttribute RegionQueryDTO query) {
        // token 从 Redis 自动读取，无需客户端传入
        String token = tokenCacheService.getAccessToken();
        if (token == null) {
            return Mono.error(new RuntimeException("请先调用 /login 获取 token"));
        }
        return bladeApiService.getRegionList(token, query);
    }

    @GetMapping("/region/list-test")
    public Mono<String> getRegionListTest(
            @RequestHeader("Authorization") String bearerToken,
            @ModelAttribute RegionQueryDTO query) {
        // 调试接口：绕过 Redis，直接用请求头传入的 token 调用 BladeX
        String token = bearerToken.replace("Bearer ", "");
        return bladeApiService.getRegionList(token, query);
    }
}
