package com.zhrj.exam.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("region_ledger")
public class RegionLedger {

    /** 区划编号（主键） */
    @TableId(type = IdType.INPUT)
    private String code;

    /** 父区划编号 */
    private String parentCode;

    /** 祖区划编号 */
    private String ancestors;

    /** 区划名称 */
    private String name;

    /** 省级区划编号 */
    private String provinceCode;

    /** 省级名称 */
    private String provinceName;

    /** 市级区划编号 */
    private String cityCode;

    /** 市级名称 */
    private String cityName;

    /** 区级区划编号 */
    private String districtCode;

    /** 区级名称 */
    private String districtName;

    /** 镇级区划编号 */
    private String townCode;

    /** 镇级名称 */
    private String townName;

    /** 村级区划编号 */
    private String villageCode;

    /** 村级名称 */
    private String villageName;

    /** 层级 */
    private Integer level;

    /** 排序 */
    private Integer sort;

    /** 备注 */
    private String remark;

    /** 最后同步时间 */
    private LocalDateTime syncTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
