-- 用户台账同步表（在 blade-demo 数据库中执行）
CREATE TABLE IF NOT EXISTS `user_ledger` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint DEFAULT NULL COMMENT 'BladeX用户ID',
  `tenant_id` varchar(12) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '租户ID',
  `account` varchar(45) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '账号',
  `name` varchar(45) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '昵称',
  `real_name` varchar(45) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '真实姓名',
  `email` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '邮箱',
  `phone` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '手机号',
  `sex` int DEFAULT NULL COMMENT '性别(1-男 2-女)',
  `role_id` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '角色ID',
  `dept_id` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '部门ID',
  `post_id` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '岗位ID',
  `status` int DEFAULT '1' COMMENT '状态(1-启用 0-禁用)',
  `sync_time` datetime DEFAULT NULL COMMENT '最后同步时间',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '修改时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_user_id` (`user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='用户台账同步表';

-- 区划数据同步表（在 blade-demo 数据库中执行）
CREATE TABLE IF NOT EXISTS `region_ledger` (
  `code` varchar(64) COLLATE utf8mb4_general_ci NOT NULL COMMENT '区划编号',
  `parent_code` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '父区划编号',
  `ancestors` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '祖区划编号',
  `name` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '区划名称',
  `province_code` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '省级区划编号',
  `province_name` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '省级名称',
  `city_code` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '市级区划编号',
  `city_name` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '市级名称',
  `district_code` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '区级区划编号',
  `district_name` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '区级名称',
  `town_code` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '镇级区划编号',
  `town_name` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '镇级名称',
  `village_code` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '村级区划编号',
  `village_name` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '村级名称',
  `level` int DEFAULT NULL COMMENT '层级',
  `sort` int DEFAULT NULL COMMENT '排序',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `sync_time` datetime DEFAULT NULL COMMENT '最后同步时间',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '修改时间',
  PRIMARY KEY (`code`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='区划数据同步表';

-- 同步日志表（在 blade-demo 数据库中执行）
CREATE TABLE IF NOT EXISTS `sync_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sync_date` date DEFAULT NULL COMMENT '同步日期',
  `data_type` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '数据类型(user/region)',
  `prev_total` int DEFAULT NULL COMMENT '同步前本地总数',
  `new_count` int DEFAULT NULL COMMENT '新增记录数',
  `deleted_count` int DEFAULT NULL COMMENT '已删除记录数',
  `after_total` int DEFAULT NULL COMMENT '同步后本地总数',
  `remote_total` int DEFAULT NULL COMMENT '远程API总数',
  `duration` bigint DEFAULT NULL COMMENT '同步耗时(秒)',
  `sync_time` datetime DEFAULT NULL COMMENT '执行时间',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_sync_date_type` (`sync_date`, `data_type`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci ROW_FORMAT=DYNAMIC COMMENT='同步日志表';
