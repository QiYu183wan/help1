-- ============================================================
-- 邻时（Help）——社区技能互助与微服务平台
-- 数据库建表脚本（MySQL 8.0+，InnoDB / utf8mb4）
-- 说明：
--   1. 所有核心业务表均保留 created_at / updated_at 审计字段；
--   2. 核心记录不做物理删除，使用 status 或 deleted 逻辑删除；
--   3. 外键统一 ON DELETE RESTRICT，避免历史互助记录被误删。
-- ============================================================

CREATE DATABASE IF NOT EXISTS `help`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;
USE `help`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `announcement`;
DROP TABLE IF EXISTS `report`;
DROP TABLE IF EXISTS `review`;
DROP TABLE IF EXISTS `help_record`;
DROP TABLE IF EXISTS `invitation`;
DROP TABLE IF EXISTS `help_request`;
DROP TABLE IF EXISTS `user_available_slot`;
DROP TABLE IF EXISTS `user_skill`;
DROP TABLE IF EXISTS `skill_category`;
DROP TABLE IF EXISTS `sys_user_role`;
DROP TABLE IF EXISTS `sys_role`;
DROP TABLE IF EXISTS `sys_user`;
DROP TABLE IF EXISTS `region`;

SET FOREIGN_KEY_CHECKS = 1;

-- ------------------------------------------------------------
-- 1. 社区 / 区域
-- ------------------------------------------------------------
CREATE TABLE `region` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`        VARCHAR(64)     NOT NULL                COMMENT '社区/区域名称',
  `city`        VARCHAR(64)     NOT NULL DEFAULT '上海' COMMENT '所属城市',
  `description` VARCHAR(255)             DEFAULT NULL    COMMENT '区域说明',
  `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_region_city_name` (`city`, `name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '社区/区域';

-- ------------------------------------------------------------
-- 2. 用户（逻辑删除：status = DELETED）
-- ------------------------------------------------------------
CREATE TABLE `sys_user` (
  `id`                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username`          VARCHAR(32)     NOT NULL                COMMENT '登录名',
  `password_hash`     VARCHAR(100)    NOT NULL                COMMENT 'BCrypt 密码哈希，禁止存明文',
  `nickname`          VARCHAR(32)     NOT NULL                COMMENT '昵称',
  `email`             VARCHAR(128)             DEFAULT NULL    COMMENT '邮箱',
  `phone`             VARCHAR(20)              DEFAULT NULL    COMMENT '手机号（仅本人和管理员可见）',
  `avatar_url`        VARCHAR(255)             DEFAULT NULL    COMMENT '头像地址',
  `bio`               VARCHAR(500)             DEFAULT NULL    COMMENT '个人简介',
  `region_id`         BIGINT UNSIGNED          DEFAULT NULL    COMMENT '所属社区/区域',
  `service_mode_pref` VARCHAR(16)     NOT NULL DEFAULT 'BOTH'  COMMENT '服务方式偏好：ONLINE/OFFLINE/BOTH',
  `status`            VARCHAR(16)     NOT NULL DEFAULT 'ACTIVE' COMMENT '账号状态：ACTIVE/DISABLED/DELETED',
  `last_login_at`     DATETIME                 DEFAULT NULL    COMMENT '最近登录时间',
  `created_at`        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_username` (`username`),
  UNIQUE KEY `uk_user_email` (`email`),
  UNIQUE KEY `uk_user_phone` (`phone`),
  KEY `idx_user_region` (`region_id`),
  KEY `idx_user_status` (`status`),
  CONSTRAINT `fk_user_region` FOREIGN KEY (`region_id`) REFERENCES `region` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_user_service_mode` CHECK (`service_mode_pref` IN ('ONLINE', 'OFFLINE', 'BOTH')),
  CONSTRAINT `ck_user_status` CHECK (`status` IN ('ACTIVE', 'DISABLED', 'DELETED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户';

-- ------------------------------------------------------------
-- 3. 角色与用户角色（RBAC）
--    GUEST 为匿名访问级别，不分配给具体账号；
--    账号只分配 USER / ADMIN。
-- ------------------------------------------------------------
CREATE TABLE `sys_role` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `code`        VARCHAR(16)     NOT NULL                COMMENT '角色编码：GUEST/USER/ADMIN',
  `name`        VARCHAR(32)     NOT NULL                COMMENT '角色名称',
  `description` VARCHAR(255)             DEFAULT NULL    COMMENT '角色说明',
  `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_code` (`code`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色';

CREATE TABLE `sys_user_role` (
  `user_id`    BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
  `role_id`    BIGINT UNSIGNED NOT NULL COMMENT '角色ID',
  `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
  PRIMARY KEY (`user_id`, `role_id`),
  KEY `idx_user_role_role` (`role_id`),
  CONSTRAINT `fk_user_role_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_user_role_role` FOREIGN KEY (`role_id`) REFERENCES `sys_role` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户-角色关联';

-- ------------------------------------------------------------
-- 4. 技能分类 / 用户技能 / 用户可用时间
-- ------------------------------------------------------------
CREATE TABLE `skill_category` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `code`        VARCHAR(32)     NOT NULL                COMMENT '分类编码',
  `name`        VARCHAR(32)     NOT NULL                COMMENT '分类名称',
  `description` VARCHAR(255)             DEFAULT NULL    COMMENT '分类说明',
  `status`      VARCHAR(16)     NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED/DISABLED',
  `sort_order`  INT             NOT NULL DEFAULT 0       COMMENT '排序值',
  `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_code` (`code`),
  UNIQUE KEY `uk_category_name` (`name`),
  KEY `idx_category_status_sort` (`status`, `sort_order`),
  CONSTRAINT `ck_category_status` CHECK (`status` IN ('ENABLED', 'DISABLED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '技能分类';

CREATE TABLE `user_skill` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`      BIGINT UNSIGNED NOT NULL                COMMENT '用户ID',
  `category_id`  BIGINT UNSIGNED NOT NULL                COMMENT '技能分类ID',
  `tag`          VARCHAR(32)     NOT NULL                COMMENT '技能标签，如“英语口语”',
  `skill_level`  VARCHAR(16)     NOT NULL DEFAULT 'INTERMEDIATE' COMMENT '熟练度：BEGINNER/INTERMEDIATE/EXPERT',
  `created_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_skill` (`user_id`, `category_id`, `tag`),
  KEY `idx_user_skill_category` (`category_id`),
  KEY `idx_user_skill_tag` (`tag`),
  CONSTRAINT `fk_user_skill_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_user_skill_category` FOREIGN KEY (`category_id`) REFERENCES `skill_category` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_user_skill_level` CHECK (`skill_level` IN ('BEGINNER', 'INTERMEDIATE', 'EXPERT'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户技能标签';

CREATE TABLE `user_available_slot` (
  `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`    BIGINT UNSIGNED NOT NULL                COMMENT '用户ID',
  `weekday`    TINYINT         NOT NULL                COMMENT '星期：1=周一 … 7=周日',
  `start_time` TIME            NOT NULL                COMMENT '开始时间',
  `end_time`   TIME            NOT NULL                COMMENT '结束时间',
  `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_slot` (`user_id`, `weekday`, `start_time`, `end_time`),
  KEY `idx_slot_user_weekday` (`user_id`, `weekday`),
  CONSTRAINT `fk_slot_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_slot_weekday` CHECK (`weekday` BETWEEN 1 AND 7),
  CONSTRAINT `ck_slot_time` CHECK (`start_time` < `end_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户可用时间段';

-- ------------------------------------------------------------
-- 5. 互助需求（逻辑删除：deleted = 1，同时 status 保留业务状态）
-- ------------------------------------------------------------
CREATE TABLE `help_request` (
  `id`                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`             BIGINT UNSIGNED NOT NULL                COMMENT '发布者ID（求助方或帮助方）',
  `title`               VARCHAR(100)    NOT NULL                COMMENT '标题',
  `description`         TEXT            NOT NULL                COMMENT '详细描述',
  `request_type`        VARCHAR(16)     NOT NULL                COMMENT '类型：SEEK_HELP=我需要帮助 / OFFER_HELP=我可以提供帮助',
  `category_id`         BIGINT UNSIGNED NOT NULL                COMMENT '技能分类ID',
  `tags`                VARCHAR(200)             DEFAULT NULL    COMMENT '技能标签，英文逗号分隔',
  `duration_minutes`    INT             NOT NULL                COMMENT '预计时长（分钟），15-60',
  `service_mode`        VARCHAR(16)     NOT NULL                COMMENT '服务方式：ONLINE/OFFLINE/BOTH',
  `region_id`           BIGINT UNSIGNED NOT NULL                COMMENT '社区/区域ID',
  `available_time_desc` VARCHAR(255)             DEFAULT NULL    COMMENT '可服务时间文字描述',
  `available_weekday`   TINYINT                  DEFAULT NULL    COMMENT '结构化可服务星期：1-7',
  `available_start_time` TIME                    DEFAULT NULL    COMMENT '结构化可服务开始时间',
  `available_end_time`  TIME                    DEFAULT NULL    COMMENT '结构化可服务结束时间',
  `status`              VARCHAR(16)     NOT NULL DEFAULT 'PENDING_MATCH' COMMENT '状态：PENDING_MATCH/INVITING/IN_PROGRESS/COMPLETED/CANCELLED/HIDDEN',
  `view_count`          INT             NOT NULL DEFAULT 0       COMMENT '浏览次数',
  `deleted`             TINYINT         NOT NULL DEFAULT 0       COMMENT '逻辑删除：0=否 1=是',
  `created_at`          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_request_status_created` (`status`, `deleted`, `created_at`),
  KEY `idx_request_type_status` (`request_type`, `status`),
  KEY `idx_request_category_status` (`category_id`, `status`),
  KEY `idx_request_region_status` (`region_id`, `status`),
  KEY `idx_request_user_created` (`user_id`, `created_at`),
  KEY `idx_request_service_mode` (`service_mode`),
  KEY `idx_request_title` (`title`(32)),
  CONSTRAINT `fk_request_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_request_category` FOREIGN KEY (`category_id`) REFERENCES `skill_category` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_request_region` FOREIGN KEY (`region_id`) REFERENCES `region` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_request_type` CHECK (`request_type` IN ('SEEK_HELP', 'OFFER_HELP')),
  CONSTRAINT `ck_request_mode` CHECK (`service_mode` IN ('ONLINE', 'OFFLINE', 'BOTH')),
  CONSTRAINT `ck_request_status` CHECK (`status` IN ('PENDING_MATCH', 'INVITING', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED', 'HIDDEN')),
  CONSTRAINT `ck_request_duration` CHECK (`duration_minutes` BETWEEN 15 AND 60)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '互助需求';

-- ------------------------------------------------------------
-- 6. 邀约
-- ------------------------------------------------------------
CREATE TABLE `invitation` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `request_id`    BIGINT UNSIGNED NOT NULL                COMMENT '需求ID',
  `inviter_id`    BIGINT UNSIGNED NOT NULL                COMMENT '发起邀约的用户ID',
  `invitee_id`    BIGINT UNSIGNED NOT NULL                COMMENT '被邀约用户ID（等于需求发布者）',
  `message`       VARCHAR(500)             DEFAULT NULL    COMMENT '邀约留言',
  `proposed_time` DATETIME                 DEFAULT NULL    COMMENT '建议服务时间',
  `status`        VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING/ACCEPTED/REJECTED/WITHDRAWN/COMPLETED',
  `reject_reason` VARCHAR(255)             DEFAULT NULL    COMMENT '拒绝原因',
  `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_invitation_request_status` (`request_id`, `status`),
  KEY `idx_invitation_inviter_status` (`inviter_id`, `status`),
  KEY `idx_invitation_invitee_status` (`invitee_id`, `status`),
  KEY `idx_invitation_created` (`created_at`),
  CONSTRAINT `fk_invitation_request` FOREIGN KEY (`request_id`) REFERENCES `help_request` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_invitation_inviter` FOREIGN KEY (`inviter_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_invitation_invitee` FOREIGN KEY (`invitee_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_invitation_status` CHECK (`status` IN ('PENDING', 'ACCEPTED', 'REJECTED', 'WITHDRAWN', 'COMPLETED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '邀约';

-- ------------------------------------------------------------
-- 7. 互助记录（一次邀约被接受后生成，记录求助方/帮助方与双方确认）
-- ------------------------------------------------------------
CREATE TABLE `help_record` (
  `id`                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `request_id`        BIGINT UNSIGNED NOT NULL                COMMENT '需求ID',
  `invitation_id`     BIGINT UNSIGNED NOT NULL                COMMENT '邀约ID',
  `seeker_id`         BIGINT UNSIGNED NOT NULL                COMMENT '求助方用户ID',
  `helper_id`         BIGINT UNSIGNED NOT NULL                COMMENT '帮助方用户ID',
  `status`            VARCHAR(16)     NOT NULL DEFAULT 'IN_PROGRESS' COMMENT '状态：IN_PROGRESS/PENDING_CONFIRM/COMPLETED/CANCELLED',
  `seeker_confirmed`  TINYINT         NOT NULL DEFAULT 0       COMMENT '求助方是否确认完成',
  `helper_confirmed`  TINYINT         NOT NULL DEFAULT 0       COMMENT '帮助方是否确认完成',
  `finished_at`       DATETIME                 DEFAULT NULL    COMMENT '完成时间',
  `created_at`        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_record_request` (`request_id`),
  UNIQUE KEY `uk_record_invitation` (`invitation_id`),
  KEY `idx_record_seeker` (`seeker_id`, `created_at`),
  KEY `idx_record_helper` (`helper_id`, `created_at`),
  KEY `idx_record_status` (`status`),
  CONSTRAINT `fk_record_request` FOREIGN KEY (`request_id`) REFERENCES `help_request` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_record_invitation` FOREIGN KEY (`invitation_id`) REFERENCES `invitation` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_record_seeker` FOREIGN KEY (`seeker_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_record_helper` FOREIGN KEY (`helper_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_record_status` CHECK (`status` IN ('IN_PROGRESS', 'PENDING_CONFIRM', 'COMPLETED', 'CANCELLED')),
  CONSTRAINT `ck_record_seek_confirm` CHECK (`seeker_confirmed` IN (0, 1)),
  CONSTRAINT `ck_record_helper_confirm` CHECK (`helper_confirmed` IN (0, 1)),
  CONSTRAINT `ck_record_users` CHECK (`seeker_id` <> `helper_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '互助记录';

-- ------------------------------------------------------------
-- 8. 评价（每条互助记录中，每个用户只能评价一次）
-- ------------------------------------------------------------
CREATE TABLE `review` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `record_id`    BIGINT UNSIGNED NOT NULL                COMMENT '互助记录ID',
  `from_user_id` BIGINT UNSIGNED NOT NULL                COMMENT '评价人',
  `to_user_id`   BIGINT UNSIGNED NOT NULL                COMMENT '被评价人',
  `rating`       TINYINT         NOT NULL                COMMENT '评分 1-5',
  `content`      VARCHAR(500)             DEFAULT NULL    COMMENT '评价内容',
  `created_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_review_record_from` (`record_id`, `from_user_id`),
  KEY `idx_review_to_user` (`to_user_id`, `created_at`),
  CONSTRAINT `fk_review_record` FOREIGN KEY (`record_id`) REFERENCES `help_record` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_review_from` FOREIGN KEY (`from_user_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_review_to` FOREIGN KEY (`to_user_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_review_rating` CHECK (`rating` BETWEEN 1 AND 5),
  CONSTRAINT `ck_review_users` CHECK (`from_user_id` <> `to_user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '互助评价';

-- ------------------------------------------------------------
-- 9. 举报
-- ------------------------------------------------------------
CREATE TABLE `report` (
  `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `reporter_id`   BIGINT UNSIGNED NOT NULL                COMMENT '举报人',
  `target_type`   VARCHAR(16)     NOT NULL                COMMENT '举报对象类型：REQUEST/USER',
  `target_id`     BIGINT UNSIGNED NOT NULL                COMMENT '举报对象ID',
  `reason`        VARCHAR(64)     NOT NULL                COMMENT '举报原因',
  `description`   VARCHAR(500)             DEFAULT NULL    COMMENT '补充说明',
  `status`        VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING/PROCESSED/REJECTED',
  `handler_id`    BIGINT UNSIGNED          DEFAULT NULL    COMMENT '处理管理员ID',
  `handle_result` VARCHAR(500)             DEFAULT NULL    COMMENT '处理结果说明',
  `handled_at`    DATETIME                 DEFAULT NULL    COMMENT '处理时间',
  `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_report_status_created` (`status`, `created_at`),
  KEY `idx_report_target` (`target_type`, `target_id`),
  KEY `idx_report_reporter` (`reporter_id`),
  CONSTRAINT `fk_report_reporter` FOREIGN KEY (`reporter_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_report_handler` FOREIGN KEY (`handler_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_report_target_type` CHECK (`target_type` IN ('REQUEST', 'USER')),
  CONSTRAINT `ck_report_status` CHECK (`status` IN ('PENDING', 'PROCESSED', 'REJECTED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '举报';

-- ------------------------------------------------------------
-- 10. 平台公告
-- ------------------------------------------------------------
CREATE TABLE `announcement` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title`        VARCHAR(100)    NOT NULL                COMMENT '标题',
  `content`      TEXT            NOT NULL                COMMENT '正文',
  `status`       VARCHAR(16)     NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT/PUBLISHED/OFFLINE',
  `admin_id`     BIGINT UNSIGNED NOT NULL                COMMENT '发布管理员ID',
  `published_at` DATETIME                 DEFAULT NULL    COMMENT '发布时间',
  `created_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_announcement_status_publish` (`status`, `published_at`),
  CONSTRAINT `fk_announcement_admin` FOREIGN KEY (`admin_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `ck_announcement_status` CHECK (`status` IN ('DRAFT', 'PUBLISHED', 'OFFLINE'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '平台公告';
