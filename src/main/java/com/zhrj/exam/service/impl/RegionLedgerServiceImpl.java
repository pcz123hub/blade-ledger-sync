package com.zhrj.exam.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zhrj.exam.entity.RegionLedger;
import com.zhrj.exam.mapper.RegionLedgerMapper;
import com.zhrj.exam.service.RegionLedgerService;
import org.springframework.stereotype.Service;

@Service
public class RegionLedgerServiceImpl extends ServiceImpl<RegionLedgerMapper, RegionLedger> implements RegionLedgerService {

    @Override
    public void saveOrUpdateByCode(RegionLedger ledger) {
        // 按区划编号 code 查询，存在则覆盖更新，不存在则插入（增量同步核心逻辑）
        RegionLedger exist = lambdaQuery().eq(RegionLedger::getCode, ledger.getCode()).one();
        if (exist != null) {
            updateById(ledger);
        } else {
            save(ledger);
        }
    }
}
