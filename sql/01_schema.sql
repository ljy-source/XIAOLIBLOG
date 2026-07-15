-- =====================================================
-- Vue + Spring Boot 博客系统 数据库初始化脚本
-- ⚠️ 已废弃（DEPRECATED）：本文件为含 DROP DATABASE 的全量重建脚本，仅作本地手动重置参考。
--    运行时数据库结构以 Flyway 迁移脚本为准：
--      blog-server/src/main/resources/db/migration/V1__init.sql （表结构 + 基础种子）
--      V2__indexes.sql / V3__comment_index.sql / V4__seed_config.sql
--    二者可能不一致；切勿在生产环境直接执行本文件（会清空数据）。
-- =====================================================

DROP DATABASE IF EXISTS blog_system;
CREATE DATABASE blog_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE blog_system;

-- -----------------------------------------------------
-- 1. 用户表 blog_user
-- -----------------------------------------------------
DROP TABLE IF EXISTS blog_user;
CREATE TABLE blog_user (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username     VARCHAR(50)  NOT NULL COMMENT '用户名',
    password     VARCHAR(100) NOT NULL COMMENT '密码(BCrypt)',
    nickname     VARCHAR(50)           DEFAULT NULL COMMENT '昵称',
    email        VARCHAR(100)          DEFAULT NULL COMMENT '邮箱',
    avatar       VARCHAR(255)          DEFAULT NULL COMMENT '头像URL',
    bio          VARCHAR(500)          DEFAULT NULL COMMENT '个人简介',
    role         TINYINT      NOT NULL DEFAULT 2 COMMENT '角色: 1管理员 2普通用户',
    status       TINYINT      NOT NULL DEFAULT 1 COMMENT '状态: 0禁用 1正常',
    last_login_time  DATETIME          DEFAULT NULL COMMENT '最后登录时间',
    last_login_ip    VARCHAR(50)      DEFAULT NULL COMMENT '最后登录IP',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted      TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    UNIQUE KEY uk_email (email),
    KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- -----------------------------------------------------
-- 2. 分类表 blog_category
-- -----------------------------------------------------
DROP TABLE IF EXISTS blog_category;
CREATE TABLE blog_category (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    name         VARCHAR(50)  NOT NULL COMMENT '分类名',
    description  VARCHAR(255)          DEFAULT NULL COMMENT '描述',
    cover_image  VARCHAR(255)          DEFAULT NULL COMMENT '封面图',
    parent_id    BIGINT       NOT NULL DEFAULT 0 COMMENT '父分类ID, 0=顶级',
    sort         INT          NOT NULL DEFAULT 0 COMMENT '排序, 升序',
    article_count INT         NOT NULL DEFAULT 0 COMMENT '文章数',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted      TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_name (name),
    KEY idx_parent_id (parent_id),
    KEY idx_sort (sort)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='分类表';

-- -----------------------------------------------------
-- 3. 标签表 blog_tag
-- -----------------------------------------------------
DROP TABLE IF EXISTS blog_tag;
CREATE TABLE blog_tag (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    name         VARCHAR(50)  NOT NULL COMMENT '标签名',
    color        VARCHAR(20)           DEFAULT NULL COMMENT '颜色',
    description  VARCHAR(255)          DEFAULT NULL COMMENT '描述',
    article_count INT         NOT NULL DEFAULT 0 COMMENT '文章数',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted      TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='标签表';

-- -----------------------------------------------------
-- 4. 文章表 blog_article
-- -----------------------------------------------------
DROP TABLE IF EXISTS blog_article;
CREATE TABLE blog_article (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    title        VARCHAR(200) NOT NULL COMMENT '文章标题',
    summary      VARCHAR(500)          DEFAULT NULL COMMENT '摘要',
    content      LONGTEXT              DEFAULT NULL COMMENT 'Markdown正文',
    html_content LONGTEXT              DEFAULT NULL COMMENT '渲染后HTML',
    cover_image  VARCHAR(255)          DEFAULT NULL COMMENT '封面图',
    category_id  BIGINT                DEFAULT NULL COMMENT '分类ID',
    user_id      BIGINT       NOT NULL COMMENT '作者ID',
    status       TINYINT      NOT NULL DEFAULT 0 COMMENT '状态: 0草稿 1已发布 2已下架 3待审核',
    is_top       TINYINT      NOT NULL DEFAULT 0 COMMENT '是否置顶',
    is_featured  TINYINT      NOT NULL DEFAULT 0 COMMENT '是否精华',
    view_count   INT          NOT NULL DEFAULT 0 COMMENT '浏览量',
    like_count   INT          NOT NULL DEFAULT 0 COMMENT '点赞数',
    comment_count INT         NOT NULL DEFAULT 0 COMMENT '评论数',
    collect_count INT         NOT NULL DEFAULT 0 COMMENT '收藏数',
    publish_time DATETIME              DEFAULT NULL COMMENT '发布时间',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted      TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_category_id (category_id),
    KEY idx_user_id (user_id),
    KEY idx_status_create (status, create_time),
    KEY idx_top_create (is_top, create_time),
    KEY idx_publish_time (publish_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文章表';

-- -----------------------------------------------------
-- 5. 文章-标签关联表 blog_article_tag
-- -----------------------------------------------------
DROP TABLE IF EXISTS blog_article_tag;
CREATE TABLE blog_article_tag (
    article_id   BIGINT       NOT NULL,
    tag_id       BIGINT       NOT NULL,
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (article_id, tag_id),
    KEY idx_tag_id (tag_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文章-标签关联';

-- -----------------------------------------------------
-- 6. 评论表 blog_comment
-- -----------------------------------------------------
DROP TABLE IF EXISTS blog_comment;
CREATE TABLE blog_comment (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    article_id   BIGINT       NOT NULL COMMENT '文章ID',
    user_id      BIGINT                DEFAULT NULL COMMENT '用户ID(游客为NULL)',
    nickname     VARCHAR(50)  NOT NULL COMMENT '昵称',
    email        VARCHAR(100)          DEFAULT NULL COMMENT '邮箱',
    website      VARCHAR(255)          DEFAULT NULL COMMENT '个人网站',
    content      TEXT         NOT NULL COMMENT '评论内容',
    parent_id    BIGINT       NOT NULL DEFAULT 0 COMMENT '父评论ID, 0=顶层',
    reply_user_id BIGINT               DEFAULT NULL COMMENT '回复目标用户ID',
    reply_nickname VARCHAR(50)         DEFAULT NULL COMMENT '回复目标昵称',
    status       TINYINT      NOT NULL DEFAULT 1 COMMENT '状态: 0待审核 1已通过 2已屏蔽',
    like_count   INT          NOT NULL DEFAULT 0 COMMENT '点赞数',
    ip           VARCHAR(50)           DEFAULT NULL COMMENT '评论IP',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted      TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_article_id (article_id),
    KEY idx_parent_id (parent_id),
    KEY idx_user_id (user_id),
    KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论表';

-- -----------------------------------------------------
-- 7. 评论点赞表 blog_comment_like
-- -----------------------------------------------------
DROP TABLE IF EXISTS blog_comment_like;
CREATE TABLE blog_comment_like (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    comment_id   BIGINT       NOT NULL,
    user_id      BIGINT       NOT NULL,
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_comment_user (comment_id, user_id),
    KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论点赞';

-- -----------------------------------------------------
-- 8. 点赞收藏表 blog_like_collect
-- -----------------------------------------------------
DROP TABLE IF EXISTS blog_like_collect;
CREATE TABLE blog_like_collect (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    user_id      BIGINT       NOT NULL,
    article_id   BIGINT       NOT NULL,
    type         TINYINT      NOT NULL COMMENT '1点赞 2收藏',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_article_type (user_id, article_id, type),
    KEY idx_article_id (article_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='点赞收藏';

-- -----------------------------------------------------
-- 9. 操作日志表 sys_operation_log
-- -----------------------------------------------------
DROP TABLE IF EXISTS sys_operation_log;
CREATE TABLE sys_operation_log (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    user_id      BIGINT                DEFAULT NULL,
    username     VARCHAR(50)           DEFAULT NULL,
    module       VARCHAR(50)           DEFAULT NULL,
    operation    VARCHAR(100)          DEFAULT NULL,
    method       VARCHAR(255)          DEFAULT NULL,
    params       TEXT                  DEFAULT NULL,
    ip           VARCHAR(50)           DEFAULT NULL,
    user_agent   VARCHAR(500)          DEFAULT NULL,
    status       TINYINT      NOT NULL DEFAULT 1 COMMENT '1成功 0失败',
    error_msg    TEXT                  DEFAULT NULL,
    cost_time    BIGINT                DEFAULT NULL COMMENT '耗时ms',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志';

-- -----------------------------------------------------
-- 10. 登录日志表 sys_login_log
-- -----------------------------------------------------
DROP TABLE IF EXISTS sys_login_log;
CREATE TABLE sys_login_log (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    username     VARCHAR(50)           DEFAULT NULL,
    ip           VARCHAR(50)           DEFAULT NULL,
    location     VARCHAR(100)          DEFAULT NULL,
    browser      VARCHAR(50)           DEFAULT NULL,
    os           VARCHAR(50)           DEFAULT NULL,
    status       TINYINT      NOT NULL DEFAULT 1 COMMENT '1成功 0失败',
    message      VARCHAR(255)          DEFAULT NULL,
    login_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_username (username),
    KEY idx_login_time (login_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='登录日志';

-- -----------------------------------------------------
-- 11. 友情链接表 blog_friend_link
-- -----------------------------------------------------
DROP TABLE IF EXISTS blog_friend_link;
CREATE TABLE blog_friend_link (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    name         VARCHAR(50)  NOT NULL,
    url          VARCHAR(255) NOT NULL,
    avatar       VARCHAR(255)          DEFAULT NULL,
    description  VARCHAR(255)          DEFAULT NULL,
    sort         INT          NOT NULL DEFAULT 0,
    status       TINYINT      NOT NULL DEFAULT 1 COMMENT '0隐藏 1显示',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted      TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_sort (sort)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='友情链接';

-- -----------------------------------------------------
-- 12. 站点配置表 blog_site_config
-- -----------------------------------------------------
DROP TABLE IF EXISTS blog_site_config;
CREATE TABLE blog_site_config (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    config_key   VARCHAR(100) NOT NULL,
    config_value TEXT,
    description  VARCHAR(255)          DEFAULT NULL,
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_key (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站点配置';

-- =====================================================
-- 初始化数据
-- =====================================================

-- 默认用户由后端 DataInitializer 在首次启动时创建 (密码 123456, BCrypt cost=12)
-- 账号: admin/123456 (管理员)   user/123456 (普通用户)

INSERT INTO blog_category (name, description, sort) VALUES
('后端开发', 'Java/Spring/中间件等', 1),
('前端开发', 'Vue/React/工程化', 2),
('数据库', 'MySQL/Redis/ES', 3),
('随笔', '生活与思考', 4);

INSERT INTO blog_tag (name, color, description) VALUES
('Spring Boot', '#67C23A', 'Spring Boot'),
('Vue3', '#409EFF', 'Vue3'),
('MySQL', '#F56C6C', 'MySQL'),
('Redis', '#E6A23C', 'Redis'),
('Java', '#909399', 'Java'),
('TypeScript', '#3179BA', 'TypeScript');

INSERT INTO blog_friend_link (name, url, description, sort) VALUES
('Vue 官方', 'https://vuejs.org', 'Vue.js 官方文档', 1),
('Spring 官方', 'https://spring.io', 'Spring 官方', 2),
('MyBatis-Plus', 'https://baomidou.com', 'MyBatis-Plus 官方', 3);

INSERT INTO blog_site_config (config_key, config_value, description) VALUES
('site.name', '小李的博客', '站点名称'),
('site.logo', '', '站点logo'),
('site.description', '分享技术,记录生活', '站点描述'),
('site.keywords', '博客,Spring Boot,Vue3,Java', 'SEO关键词'),
('site.footer', 'Copyright © 2026 小李的博客', '页脚'),
('comment.audit', '0', '评论是否需要审核 0否 1是'),
('comment.allow_guest', '1', '是否允许游客评论'),
('article.audit', '1', 'UGC文章是否需要审核 0否 1是'),
('site.baseUrl', 'http://localhost:5174', '站点公开基址(用于RSS/Sitemap/OG链接)');
