-- =====================================================
-- V4 补齐站点配置种子，消除与代码的漂移
-- 说明：
--   V1 初始化未包含 UGC 审核开关(article.audit) 与站点基址(site.baseUrl)，
--   导致全新部署时后端读取为 null（UserPostController 审核逻辑、FeedController RSS/Sitemap 基址）。
--   此处用 INSERT IGNORE 补齐，已存在则跳过（幂等，可重复执行）。
-- =====================================================

INSERT IGNORE INTO blog_site_config (config_key, config_value, description) VALUES
('article.audit', '1', 'UGC文章是否需要审核 0否 1是'),
('site.baseUrl', 'http://localhost:5174', '站点公开基址(用于RSS/Sitemap/OG链接)');
