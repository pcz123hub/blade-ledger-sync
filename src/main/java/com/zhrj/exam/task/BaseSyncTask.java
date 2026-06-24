package com.zhrj.exam.task;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhrj.exam.config.AuthInfo;
import com.zhrj.exam.service.BladeApiService;
import com.zhrj.exam.service.BladeAuthService;
import com.zhrj.exam.service.TokenCacheService;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import java.io.ByteArrayInputStream;

@Slf4j
public abstract class BaseSyncTask {

    @Autowired
    protected BladeAuthService bladeAuthService;
    @Autowired
    protected BladeApiService bladeApiService;
    @Autowired
    protected TokenCacheService tokenCacheService;
    @Autowired
    protected MinioClient minioClient;

    @Value("${minio.bucket:blade-ledger}")
    protected String bucket;

    @Value("${blade.admin.password}")
    protected String adminPassword;

    @Value("${blade.admin.tenantId}")
    private String adminTenantId;

    @Value("${blade.admin.username}")
    private String adminUsername;

    protected final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 先从 Redis 取 token，不存在则调用 BladeX 登录并缓存到 Redis
     */
    protected String getOrLoginToken() {
        String token = tokenCacheService.getAccessToken();
        if (token == null) {
            log.info("Redis 中无 token，尝试登录...");
            AuthInfo authInfo = bladeAuthService.getTokenBlock(adminTenantId, adminUsername, adminPassword);
            if (authInfo != null) {
                tokenCacheService.cacheToken(authInfo);
                token = authInfo.getAccessToken();
            }
        }
        return token;
    }

    /**
     * 上传 Excel 到 MinIO，bucket 不存在时自动创建
     */
    protected void uploadToMinio(byte[] data, String fileName) throws Exception {
        boolean found = minioClient.bucketExists(
                BucketExistsArgs.builder().bucket(bucket).build()
        );
        if (!found) {
            minioClient.makeBucket(
                    MakeBucketArgs.builder().bucket(bucket).build()
            );
        }

        minioClient.putObject(
                PutObjectArgs.builder()
                        .bucket(bucket)
                        .object(fileName)
                        .stream(new ByteArrayInputStream(data), data.length, -1)
                        .contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                        .build()
        );
        log.info("Excel 已上传至 MinIO: {}/{}", bucket, fileName);
    }

    protected String jsonText(JsonNode node, String field) {
        JsonNode n = node.get(field);
        return n != null && !n.isNull() ? n.asText() : null;
    }

    protected Long jsonLong(JsonNode node, String field) {
        JsonNode n = node.get(field);
        return n != null && !n.isNull() ? n.asLong() : null;
    }

    protected Integer jsonInt(JsonNode node, String field) {
        JsonNode n = node.get(field);
        return n != null && !n.isNull() ? n.asInt() : null;
    }
}
