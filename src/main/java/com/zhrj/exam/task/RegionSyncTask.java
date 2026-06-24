package com.zhrj.exam.task;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.write.style.column.LongestMatchColumnWidthStyleStrategy;
import com.fasterxml.jackson.databind.JsonNode;
import com.zhrj.exam.dto.RegionQueryDTO;
import com.zhrj.exam.entity.RegionLedger;
import com.zhrj.exam.service.RegionLedgerService;
import io.minio.MinioClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
public class RegionSyncTask extends BaseSyncTask {

    private final RegionLedgerService regionLedgerService;

    public RegionSyncTask(RegionLedgerService regionLedgerService) {
        this.regionLedgerService = regionLedgerService;
    }

    @PostConstruct
    public void init() {
        log.info("===== 区划数据同步任务启动（启动时首次执行）=====");
        executeSync();
    }

    @Scheduled(cron = "0 0 3 * * ?")
    public void scheduledSync() {
        log.info("===== 区划数据同步（定时 03:00）=====");
        executeSync();
    }

    private void executeSync() {
        // 全流程：token → 分页拉取区划 → 增量写入本地 → 生成 Excel → 上传 MinIO
        try {
            String token = getOrLoginToken();
            if (token == null) {
                log.error("获取 token 失败，跳过本次同步");
                return;
            }

            int total = syncRegions(token);
            log.info("区划数据同步完成，共同步 {} 条", total);

            byte[] excelBytes = generateExcel();
            log.info("区划 Excel 生成完成，大小: {} bytes", excelBytes.length);

            String fileName = "region_ledger_" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + ".xlsx";
            uploadToMinio(excelBytes, fileName);
            log.info("区划 Excel 上传 MinIO 完成");

        } catch (Exception e) {
            log.error("区划数据同步失败", e);
        }
    }

    private int syncRegions(String token) throws Exception {
        // 分页拉取 BladeX 区划全量数据，每页 500 条，逐条 upsert 到本地 region_ledger
        int current = 1;
        int size = 500;
        int totalCount = 0;

        while (true) {
            RegionQueryDTO query = new RegionQueryDTO();
            query.setCurrent(current);
            query.setSize(size);

            String json = bladeApiService.getRegionList(token, query).block();
            if (json == null) break;

            JsonNode root = objectMapper.readTree(json);
            if (!root.path("success").asBoolean()) break;

            JsonNode data = root.path("data");
            JsonNode records = data.path("records");
            int total = data.path("total").asInt();

            if (records == null || !records.isArray()) break;

            for (JsonNode node : records) {
                RegionLedger ledger = toRegionLedger(node);
                regionLedgerService.saveOrUpdateByCode(ledger);
                totalCount++;
            }

            log.info("  第 {} 页同步完成，累计 {} / {} 条", current, totalCount, total);

            if (current * size >= total) break;
            current++;
        }

        return totalCount;
    }

    private RegionLedger toRegionLedger(JsonNode node) {
        RegionLedger r = new RegionLedger();
        r.setCode(jsonText(node, "code"));
        r.setParentCode(jsonText(node, "parentCode"));
        r.setAncestors(jsonText(node, "ancestors"));
        r.setName(jsonText(node, "name"));
        r.setProvinceCode(jsonText(node, "provinceCode"));
        r.setProvinceName(jsonText(node, "provinceName"));
        r.setCityCode(jsonText(node, "cityCode"));
        r.setCityName(jsonText(node, "cityName"));
        r.setDistrictCode(jsonText(node, "districtCode"));
        r.setDistrictName(jsonText(node, "districtName"));
        r.setTownCode(jsonText(node, "townCode"));
        r.setTownName(jsonText(node, "townName"));
        r.setVillageCode(jsonText(node, "villageCode"));
        r.setVillageName(jsonText(node, "villageName"));
        r.setLevel(jsonInt(node, "level"));
        r.setSort(jsonInt(node, "sort"));
        r.setRemark(jsonText(node, "remark"));
        r.setSyncTime(LocalDateTime.now());
        return r;
    }

    private byte[] generateExcel() {
        List<RegionLedger> list = regionLedgerService.list(
                com.baomidou.mybatisplus.core.toolkit.Wrappers.<RegionLedger>lambdaQuery().orderByAsc(RegionLedger::getCode)
        );

        List<RegionExcelRow> rows = new ArrayList<>();
        for (RegionLedger r : list) {
            RegionExcelRow row = new RegionExcelRow();
            row.setCode(r.getCode());
            row.setParentCode(r.getParentCode());
            row.setName(r.getName());
            row.setProvinceCode(r.getProvinceCode());
            row.setProvinceName(r.getProvinceName());
            row.setCityCode(r.getCityCode());
            row.setCityName(r.getCityName());
            row.setDistrictCode(r.getDistrictCode());
            row.setDistrictName(r.getDistrictName());
            row.setTownCode(r.getTownCode());
            row.setTownName(r.getTownName());
            row.setVillageCode(r.getVillageCode());
            row.setVillageName(r.getVillageName());
            row.setLevel(r.getLevel());
            row.setSort(r.getSort());
            row.setRemark(r.getRemark());
            row.setSyncTime(r.getSyncTime());
            rows.add(row);
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        EasyExcel.write(baos, RegionExcelRow.class)
                .registerWriteHandler(new LongestMatchColumnWidthStyleStrategy())
                .sheet("区划数据")
                .doWrite(rows);
        return baos.toByteArray();
    }

    @lombok.Data
    public static class RegionExcelRow {
        @com.alibaba.excel.annotation.ExcelProperty("区划编号")
        private String code;
        @com.alibaba.excel.annotation.ExcelProperty("父区划编号")
        private String parentCode;
        @com.alibaba.excel.annotation.ExcelProperty("区划名称")
        private String name;
        @com.alibaba.excel.annotation.ExcelProperty("省级编号")
        private String provinceCode;
        @com.alibaba.excel.annotation.ExcelProperty("省级名称")
        private String provinceName;
        @com.alibaba.excel.annotation.ExcelProperty("市级编号")
        private String cityCode;
        @com.alibaba.excel.annotation.ExcelProperty("市级名称")
        private String cityName;
        @com.alibaba.excel.annotation.ExcelProperty("区级编号")
        private String districtCode;
        @com.alibaba.excel.annotation.ExcelProperty("区级名称")
        private String districtName;
        @com.alibaba.excel.annotation.ExcelProperty("镇级编号")
        private String townCode;
        @com.alibaba.excel.annotation.ExcelProperty("镇级名称")
        private String townName;
        @com.alibaba.excel.annotation.ExcelProperty("村级编号")
        private String villageCode;
        @com.alibaba.excel.annotation.ExcelProperty("村级名称")
        private String villageName;
        @com.alibaba.excel.annotation.ExcelProperty("层级")
        private Integer level;
        @com.alibaba.excel.annotation.ExcelProperty("排序")
        private Integer sort;
        @com.alibaba.excel.annotation.ExcelProperty("备注")
        private String remark;
        @com.alibaba.excel.annotation.ExcelProperty("同步时间")
        private LocalDateTime syncTime;
    }
}
