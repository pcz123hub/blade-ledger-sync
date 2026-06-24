package com.zhrj.exam.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.zhrj.exam.entity.SyncLog;
import java.time.LocalDate;

public interface SyncLogService extends IService<SyncLog> {
    /** 取指定日期的最新一条同步日志（同一日期可能有多条记录） */
    SyncLog getByDateAndType(LocalDate date, String dataType);
}
