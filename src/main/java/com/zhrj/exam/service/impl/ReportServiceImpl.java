package com.zhrj.exam.service.impl;

import com.zhrj.exam.entity.SyncLog;
import com.zhrj.exam.service.ReportService;
import com.zhrj.exam.service.SyncLogService;
import lombok.RequiredArgsConstructor;
import org.apache.poi.xwpf.usermodel.*;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private final SyncLogService syncLogService;

    @Override
    public byte[] generateUserReport(LocalDate date) throws Exception {
        // 从 sync_log 取指定日期的用户同步统计，用 Apache POI 生成 Word 文档
        SyncLog log = syncLogService.getByDateAndType(date, "user");

        int newCount = log != null ? log.getNewCount() : 0;
        int deletedCount = log != null ? log.getDeletedCount() : 0;

        String dateStr = date.format(DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.CHINA));

        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            XWPFParagraph titlePara = doc.createParagraph();
            titlePara.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun titleRun = titlePara.createRun();
            titleRun.setText(dateStr + " 台账统计报告");
            titleRun.setBold(true);
            titleRun.setFontSize(18);
            titleRun.setFontFamily("宋体");

            doc.createParagraph();

            XWPFParagraph newPara = doc.createParagraph();
            newPara.setAlignment(ParagraphAlignment.LEFT);
            XWPFRun newRun = newPara.createRun();
            newRun.setText("新增账户：" + newCount + "个");
            newRun.setFontSize(14);
            newRun.setFontFamily("宋体");

            XWPFParagraph delPara = doc.createParagraph();
            delPara.setAlignment(ParagraphAlignment.LEFT);
            XWPFRun delRun = delPara.createRun();
            delRun.setText("已删除账户：" + deletedCount + "个");
            delRun.setFontSize(14);
            delRun.setFontFamily("宋体");

            doc.write(baos);
            return baos.toByteArray();
        }
    }
}
