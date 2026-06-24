package com.zhrj.exam.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zhrj.exam.entity.SyncLog;
import com.zhrj.exam.mapper.SyncLogMapper;
import com.zhrj.exam.service.SyncLogService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class SyncLogServiceImpl extends ServiceImpl<SyncLogMapper, SyncLog> implements SyncLogService {

    @Override
    public SyncLog getByDateAndType(LocalDate date, String dataType) {
        // 同一日期可能有多条 sync_log，取最新一条；用分页而非 .one() 避免多行抛异常
        return lambdaQuery()
                .eq(SyncLog::getSyncDate, date)
                .eq(SyncLog::getDataType, dataType)
                .orderByDesc(SyncLog::getId)
                .page(new Page<>(1, 1))
                .getRecords()
                .stream()
                .findFirst()
                .orElse(null);
    }
}
