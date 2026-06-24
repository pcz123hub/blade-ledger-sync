package com.zhrj.exam.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_ledger")
public class UserLedger {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** BladeX 用户ID */
    private Long userId;

    /** 租户ID */
    private String tenantId;

    /** 账号 */
    private String account;

    /** 昵称 */
    private String name;

    /** 真实姓名 */
    private String realName;

    /** 邮箱 */
    private String email;

    /** 手机号 */
    private String phone;

    /** 性别 */
    private Integer sex;

    /** 角色ID */
    private String roleId;

    /** 部门ID */
    private String deptId;

    /** 岗位ID */
    private String postId;

    /** 用户状态 */
    private Integer status;

    /** 最后同步时间 */
    private LocalDateTime syncTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
