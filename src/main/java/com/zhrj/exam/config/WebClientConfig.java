package com.zhrj.exam.config;

import io.netty.channel.ChannelOption;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

/**
 * WebClient 配置：构建两个 WebClient Bean 分别用于认证和业务 API 调用
 *
 * bladeAuthWebClient — 内置 Basic Auth + HTTP 错误拦截器，用于 /blade-auth/token
 * bladeApiWebClient  — 无内置认证，调用时由 BladeApiServiceImpl 传入 blade-auth 请求头
 */
@Configuration
public class WebClientConfig {

    /**
     *  构建连接池配置
     */
    @Bean
    public ConnectionProvider connectionProvider() {
        return ConnectionProvider.builder("custom-pool")
                .maxConnections(100)
                .pendingAcquireTimeout(Duration.ofSeconds(5))
                .maxIdleTime(Duration.ofSeconds(10))
                .maxLifeTime(Duration.ofSeconds(30))
                .build();
    }

    /**
     * 构建HttpClient连接参数，比如设置超时
     */
    @Bean
    public HttpClient httpClient(ConnectionProvider connectionProvider) {
        return HttpClient.create(connectionProvider)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 5000)
                .responseTimeout(Duration.ofSeconds(10));
    }

    /**
     * 认证服务专用 WebClient，内置 Basic Auth + 错误响应拦截器
     */
    @Bean("bladeAuthWebClient")
    public WebClient bladeAuthWebClient(HttpClient httpClient,
                                         @Value("${third.auth.base-url}") String baseUrl) {
        String basicAuth = "Basic " + Base64.getEncoder()
                .encodeToString("saber:saber_secret".getBytes(StandardCharsets.UTF_8));

        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.AUTHORIZATION, basicAuth)
                .filter((request, next) -> next.exchange(request)
                        .flatMap(response -> {
                            if (response.statusCode().isError()) {
                                return response.bodyToMono(String.class)
                                        .flatMap(body -> Mono.error(new RuntimeException(
                                                "认证接口调用失败，状态码：" + response.statusCode() + "，响应：" + body
                                        )));
                            }
                            return Mono.just(response);
                        })
                )
                .build();
    }

    /**
     * 业务 API 专用 WebClient，无内置认证（token 由 BladeApiServiceImpl 调用时通过 blade-auth 请求头传入）
     */
    @Bean("bladeApiWebClient")
    public WebClient bladeApiWebClient(HttpClient httpClient,
                                        @Value("${third.auth.base-url}") String baseUrl) {
        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .baseUrl(baseUrl)
                .build();
    }
}
