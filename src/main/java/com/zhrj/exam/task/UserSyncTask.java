package com.zhrj.exam.task;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.write.style.column.LongestMatchColumnWidthStyleStrategy;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import com.zhrj.exam.entity.SyncLog;
import com.zhrj.exam.entity.UserLedger;
import com.zhrj.exam.service.SyncLogService;
import com.zhrj.exam.service.UserLedgerService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
public class UserSyncTask extends BaseSyncTask {

    private final UserLedgerService userLedgerService;
    private final SyncLogService syncLogService;

    public UserSyncTask(UserLedgerService userLedgerService, SyncLogService syncLogService) {
        this.userLedgerService = userLedgerService;
        this.syncLogService = syncLogService;
    }

    @PostConstruct
    public void init() {
        log.info("===== 用户台账同步任务启动（启动时首次执行）=====");
        executeSync();
    }

    @Scheduled(cron = "0 0 3 * * ?")
    public void scheduledSync() {
        log.info("===== 用户台账同步任务（定时 03:00）=====");
        executeSync();
    }

    private void executeSync() {
        // 全流程：token → 分页拉取用户 → 增量写入 → 生成 Excel → 上传 MinIO → 记录同步日志
        long start = System.currentTimeMillis();
        int prevTotal = (int) userLedgerService.count();
        int inserted = 0;
        int apiTotal = 0;

        try {
            String token = getOrLoginToken();
            if (token == null) {
                log.error("获取 token 失败，跳过本次同步");
                return;
            }

            var result = syncUsers(token);
            inserted = result.inserted;
            apiTotal = result.apiTotal;
            log.info("用户数据同步完成，新增 {} 条，共 {} 条", inserted, apiTotal);

            byte[] excelBytes = generateExcel();
            log.info("Excel 文件生成完成，大小: {} bytes", excelBytes.length);

            String fileName = "user_ledger_" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + ".xlsx";
            uploadToMinio(excelBytes, fileName);
            log.info("Excel 文件上传 MinIO 完成");

        } catch (Exception e) {
            log.error("用户台账同步失败", e);
        } finally {
            int afterTotal = (int) userLedgerService.count();
            int deleted = prevTotal + inserted - apiTotal;
            if (deleted < 0) deleted = 0;

            SyncLog logEntry = new SyncLog();
            logEntry.setSyncDate(LocalDate.now());
            logEntry.setDataType("user");
            logEntry.setPrevTotal(prevTotal);
            logEntry.setNewCount(inserted);
            logEntry.setDeletedCount(deleted);
            logEntry.setAfterTotal(afterTotal);
            logEntry.setRemoteTotal(apiTotal);
            logEntry.setDuration((System.currentTimeMillis() - start) / 1000);
            logEntry.setSyncTime(LocalDateTime.now());
            syncLogService.save(logEntry);
            log.info("同步日志已记录");
        }
    }

    private SyncResult syncUsers(String token) throws Exception {
        // 分页拉取 BladeX 用户全量数据，每页 500 条，逐条 upsert 到本地 user_ledger
        int current = 1;
        int size = 500;
        int inserted = 0;
        int apiTotal = 0;

        while (true) {
            String json = bladeApiService.getUserList(token, current, size).block();
            if (json == null) break;

            JsonNode root = objectMapper.readTree(json);
            if (!root.path("success").asBoolean()) break;

            JsonNode data = root.path("data");
            JsonNode records = data.path("records");
            apiTotal = data.path("total").asInt();

            if (records == null || !records.isArray()) break;

            for (JsonNode node : records) {
                UserLedger ledger = toUserLedger(node);
                if (userLedgerService.saveOrUpdateByUserId(ledger)) {
                    inserted++;
                }
            }

            log.info("  第 {} 页同步完成，累计 {} / {} 条", current, current * size, apiTotal);

            if (current * size >= apiTotal) break;
            current++;
        }

        return new SyncResult(inserted, apiTotal);
    }

    private record SyncResult(int inserted, int apiTotal) {}

    private UserLedger toUserLedger(JsonNode node) {
        UserLedger ledger = new UserLedger();
        ledger.setUserId(jsonLong(node, "id"));
        ledger.setTenantId(jsonText(node, "tenantId"));
        ledger.setAccount(jsonText(node, "account"));
        ledger.setName(jsonText(node, "name"));
        ledger.setRealName(jsonText(node, "realName"));
        ledger.setEmail(jsonText(node, "email"));
        ledger.setPhone(jsonText(node, "phone"));
        ledger.setSex(jsonInt(node, "sex"));
        ledger.setRoleId(jsonText(node, "roleId"));
        ledger.setDeptId(jsonText(node, "deptId"));
        ledger.setPostId(jsonText(node, "postId"));
        ledger.setStatus(jsonInt(node, "status"));
        ledger.setSyncTime(LocalDateTime.now());
        return ledger;
    }

    private byte[] generateExcel() throws IOException {
        List<UserLedger> list = userLedgerService.list(
                Wrappers.<UserLedger>lambdaQuery().orderByAsc(UserLedger::getUserId)
        );

        List<UserExcelRow> rows = new ArrayList<>();
        for (UserLedger u : list) {
            UserExcelRow row = new UserExcelRow();
            row.setUserId(u.getUserId());
            row.setTenantId(u.getTenantId());
            row.setAccount(u.getAccount());
            row.setName(u.getName());
            row.setRealName(u.getRealName());
            row.setEmail(u.getEmail());
            row.setPhone(u.getPhone());
            row.setSex(u.getSex() != null && u.getSex() == 1 ? "男" : u.getSex() != null && u.getSex() == 2 ? "女" : "");
            row.setRoleId(u.getRoleId());
            row.setDeptId(u.getDeptId());
            row.setPostId(u.getPostId());
            row.setStatus(u.getStatus() != null && u.getStatus() == 1 ? "启用" : "禁用");
            row.setSyncTime(u.getSyncTime());
            rows.add(row);
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        EasyExcel.write(baos, UserExcelRow.class)
                .registerWriteHandler(new LongestMatchColumnWidthStyleStrategy())
                .sheet("用户台账")
                .doWrite(rows);
        return baos.toByteArray();
    }

    @lombok.Data
    public static class UserExcelRow {
        @com.alibaba.excel.annotation.ExcelProperty("用户ID")
        private Long userId;
        @com.alibaba.excel.annotation.ExcelProperty("租户ID")
        private String tenantId;
        @com.alibaba.excel.annotation.ExcelProperty("账号")
        private String account;
        @com.alibaba.excel.annotation.ExcelProperty("昵称")
        private String name;
        @com.alibaba.excel.annotation.ExcelProperty("真实姓名")
        private String realName;
        @com.alibaba.excel.annotation.ExcelProperty("邮箱")
        private String email;
        @com.alibaba.excel.annotation.ExcelProperty("手机号")
        private String phone;
        @com.alibaba.excel.annotation.ExcelProperty("性别")
        private String sex;
        @com.alibaba.excel.annotation.ExcelProperty("角色ID")
        private String roleId;
        @com.alibaba.excel.annotation.ExcelProperty("部门ID")
        private String deptId;
        @com.alibaba.excel.annotation.ExcelProperty("岗位ID")
        private String postId;
        @com.alibaba.excel.annotation.ExcelProperty("状态")
        private String status;
        @com.alibaba.excel.annotation.ExcelProperty("同步时间")
        private LocalDateTime syncTime;
    }
}
