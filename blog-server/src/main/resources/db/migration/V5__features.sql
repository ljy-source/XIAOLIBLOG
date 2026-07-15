-- =====================================================
-- V5 产品增强：通知 / 关注 / 评论举报
-- 全部 CREATE TABLE IF NOT EXISTS，重复执行安全；种子用 INSERT IGNORE 守卫
-- =====================================================

-- 1. 通知表 blog_notification
CREATE TABLE IF NOT EXISTS blog_notification (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id      BIGINT       NOT NULL COMMENT '接收者用户ID',
    type         TINYINT      NOT NULL COMMENT '通知类型 1评论回复 2文章被评论 3文章被点赞 4新增关注',
    title        VARCHAR(200) NOT NULL COMMENT '通知标题',
    content      VARCHAR(500)          DEFAULT NULL COMMENT '通知正文(含摘要片段)',
    related_id   BIGINT               DEFAULT NULL COMMENT '关联业务ID(评论/文章)',
    related_user_id BIGINT            DEFAULT NULL COMMENT '触发者用户ID(游客为NULL)',
    is_read      TINYINT      NOT NULL DEFAULT 0 COMMENT '0未读 1已读',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_user_read (user_id, is_read),
    KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知表';

-- 2. 关注关系表 blog_follow
CREATE TABLE IF NOT EXISTS blog_follow (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    user_id      BIGINT       NOT NULL COMMENT '关注者(粉丝)',
    author_id    BIGINT       NOT NULL COMMENT '被关注作者',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_follower_author (user_id, author_id),
    KEY idx_author_id (author_id),
    KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='关注关系表';

-- 3. 评论举报表 blog_comment_report
CREATE TABLE IF NOT EXISTS blog_comment_report (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    comment_id   BIGINT       NOT NULL COMMENT '被举报评论ID',
    user_id      BIGINT               DEFAULT NULL COMMENT '举报人(登录用户,游客为NULL)',
    reason       VARCHAR(200) NOT NULL COMMENT '举报理由',
    status       TINYINT      NOT NULL DEFAULT 0 COMMENT '0待处理 1已处理 2已驳回',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_comment_id (comment_id),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论举报表';

-- 4. 新增站点配置项（幂等）
INSERT IGNORE INTO blog_site_config (config_key, config_value, description) VALUES
('notification.email.enabled', '0', '互动是否发送邮件通知 0关闭 1开启(需正确配置SMTP)'),
('comment.sensitive_words',    '', '评论敏感词,逗号分隔;命中后自动打码'),
('site.allow_register',        '1', '是否开放前台注册 0关闭 1开启');
