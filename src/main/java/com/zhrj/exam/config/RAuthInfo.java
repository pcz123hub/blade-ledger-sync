package com.zhrj.exam.config;

import lombok.Data;

/**
 * BladeX 认证接口通用响应外层包装，code/success/msg/data 结构
 */
@Data
public class RAuthInfo {
    private Integer code;
    private Boolean success;
    private AuthInfo data;
    private String msg;

    public static RAuthInfo ok(AuthInfo data) {
        RAuthInfo r = new RAuthInfo();
        r.code = 200;
        r.success = true;
        r.data = data;
        r.msg = "success";
        return r;
    }
}