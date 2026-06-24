package com.zhrj.exam.service.impl;

import com.zhrj.exam.dto.RegionQueryDTO;
import com.zhrj.exam.service.BladeApiService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Service
@Slf4j
public class BladeApiServiceImpl implements BladeApiService {

    private static final String BLADE_AUTH_HEADER = "blade-auth";

    private final WebClient bladeApiWebClient;

    public BladeApiServiceImpl(@Qualifier("bladeApiWebClient") WebClient bladeApiWebClient) {
        this.bladeApiWebClient = bladeApiWebClient;
    }

    @Override
    public Mono<String> get(String accessToken, String path) {
        // BladeX 业务 API 统一使用 blade-auth 自定义请求头传递 token
        return bladeApiWebClient.get()
                .uri(uriBuilder -> uriBuilder.path(path).build())
                .header(BLADE_AUTH_HEADER, "bearer " + accessToken)
                .retrieve()
                .bodyToMono(String.class);
    }

    @Override
    public Mono<String> getUserInfo(String accessToken) {
        return get(accessToken, "/blade-user/info");
    }

    @Override
    public Mono<String> getMenuRoutes(String accessToken) {
        return get(accessToken, "/blade-system/menu/routes");
    }

    @Override
    public Mono<String> getRegionList(String accessToken, RegionQueryDTO query) {
        return bladeApiWebClient.get()
                .uri(uriBuilder -> {
                    uriBuilder.path("/blade-system/region/list");
                    if (query.getCode() != null) uriBuilder.queryParam("code", query.getCode());
                    if (query.getName() != null) uriBuilder.queryParam("name", query.getName());
                    if (query.getLevel() != null) uriBuilder.queryParam("level", query.getLevel());
                    uriBuilder.queryParam("current", query.getCurrent() != null ? query.getCurrent() : 1);
                    uriBuilder.queryParam("size", query.getSize() != null ? query.getSize() : 10);
                    return uriBuilder.build();
                })
                .header(BLADE_AUTH_HEADER, "bearer " + accessToken)
                .retrieve()
                .bodyToMono(String.class);
    }

    @Override
    public Mono<String> getUserList(String accessToken, int current, int size) {
        return bladeApiWebClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/blade-user/user-list")
                        .queryParam("current", current)
                        .queryParam("size", size)
                        .build())
                .header(BLADE_AUTH_HEADER, "bearer " + accessToken)
                .retrieve()
                .bodyToMono(String.class);
    }
}
