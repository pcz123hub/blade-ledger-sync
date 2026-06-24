package com.zhrj.exam.service;

import com.zhrj.exam.dto.RegionQueryDTO;
import reactor.core.publisher.Mono;

public interface BladeApiService {
    /** 通用 GET 请求，token 通过 blade-auth 请求头传递 */
    Mono<String> get(String accessToken, String path);
    /** 获取当前用户信息 GET /blade-user/info */
    Mono<String> getUserInfo(String accessToken);
    /** 获取菜单路由 GET /blade-system/menu/routes */
    Mono<String> getMenuRoutes(String accessToken);
    /** 分页查询区划列表 GET /blade-system/region/list */
    Mono<String> getRegionList(String accessToken, RegionQueryDTO query);
    /** 分页查询用户列表 GET /blade-user/user-list */
    Mono<String> getUserList(String accessToken, int current, int size);
}
