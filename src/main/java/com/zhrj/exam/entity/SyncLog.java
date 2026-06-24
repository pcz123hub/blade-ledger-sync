package com.zhrj.exam.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("sync_log")
public class SyncLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 同步日期 */
    private LocalDate syncDate;

    /** 数据类型：user / region */
    private String dataType;

    /** 同步前本地总数 */
    private Integer prevTotal;

    /** 新增记录数 */
    private Integer newCount;

    /** 已删除记录数 */
    private Integer deletedCount;

    /** 同步后本地总数 */
    private Integer afterTotal;

    /** 远程 API 总数 */
    private Integer remoteTotal;

    /** 同步耗时(秒) */
    private Long duration;

    /** 执行时间 */
    private LocalDateTime syncTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
