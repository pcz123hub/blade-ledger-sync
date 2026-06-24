package com.zhrj.exam.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zhrj.exam.entity.UserLedger;
import com.zhrj.exam.mapper.UserLedgerMapper;
import com.zhrj.exam.service.UserLedgerService;
import org.springframework.stereotype.Service;

@Service
public class UserLedgerServiceImpl extends ServiceImpl<UserLedgerMapper, UserLedger> implements UserLedgerService {

    @Override
    public boolean saveOrUpdateByUserId(UserLedger ledger) {
        // 按 user_id 查询：存在则更新（保留自增主键），不存在则插入；返回值表示是否新增
        UserLedger exist = lambdaQuery().eq(UserLedger::getUserId, ledger.getUserId()).one();
        if (exist != null) {
            ledger.setId(exist.getId());
            updateById(ledger);
            return false;
        } else {
            save(ledger);
            return true;
        }
    }
}
