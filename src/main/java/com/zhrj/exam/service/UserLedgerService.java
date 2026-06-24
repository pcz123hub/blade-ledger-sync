package com.zhrj.exam.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.zhrj.exam.entity.UserLedger;

public interface UserLedgerService extends IService<UserLedger> {
    /** 按 user_id 唯一键 upsert，返回 true 表示新增 */
    boolean saveOrUpdateByUserId(UserLedger ledger);
}
