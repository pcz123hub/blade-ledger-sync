package com.zhrj.exam.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.zhrj.exam.entity.RegionLedger;

public interface RegionLedgerService extends IService<RegionLedger> {
    /** 按 code 主键 upsert 区划数据 */
    void saveOrUpdateByCode(RegionLedger ledger);
}
