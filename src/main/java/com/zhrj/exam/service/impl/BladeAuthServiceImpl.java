package com.zhrj.exam.service.impl;

import com.zhrj.exam.config.AuthInfo;
import com.zhrj.exam.config.RAuthInfo;
import com.zhrj.exam.service.BladeAuthService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Service
@Slf4j
public class BladeAuthServiceImpl implements BladeAuthService {

    private final WebClient bladeAuthWebClient;

    public BladeAuthServiceImpl(@Qualifier("bladeAuthWebClient") WebClient bladeAuthWebClient) {
        this.bladeAuthWebClient = bladeAuthWebClient;
    }

    @Override
    public Mono<AuthInfo> getToken(String tenantId, String username, String password) {
        // POST /blade-auth/token，BladeX OAuth2 密码模式登录，响应经 RAuthInfo 解包取出内层 data
        return bladeAuthWebClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path("/blade-auth/token")
                        .queryParam("grantType", "password")
                        .queryParam("tenantId", tenantId)
                        .queryParam("username", username)
                        .queryParam("password", password)
                        .build()
                )
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .retrieve()
                .bodyToMono(RAuthInfo.class)
                .map(res -> {
                    if (!res.getSuccess()) {
                        throw new RuntimeException("登录失败：" + res.getMsg());
                    }
                    log.info("res is {}", res);
                    return res.getData();
                });
    }

    @Override
    public Mono<AuthInfo> refreshToken(String tenantId, String refreshToken) {
        return bladeAuthWebClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path("/blade-auth/token")
                        .queryParam("grantType", "refresh_token")
                        .queryParam("tenantId", tenantId)
                        .queryParam("refreshToken", refreshToken)
                        .build()
                )
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .retrieve()
                .bodyToMono(RAuthInfo.class)
                .map(res -> {
                    if (!res.getSuccess()) {
                        throw new RuntimeException("刷新令牌失败：" + res.getMsg());
                    }
                    return res.getData();
                });
    }

    @Override
    public AuthInfo getTokenBlock(String tenantId, String username, String password) {
        // 同步阻塞版，供定时任务等非 WebFlux 上下文调用
        return getToken(tenantId, username, password).block();
    }
}
