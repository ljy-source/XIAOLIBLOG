-- =====================================================
-- V2 补充热点查询缺失的复合索引
-- 说明：
--   - blog_article(status, publish_time)：归档页按状态过滤 + 按发布时间排序（消除全表扫描）
--   - blog_like_collect(article_id, type)：我的点赞/收藏列表、按 (文章,类型) 聚合计数
-- 幂等：通过 information_schema 判断索引是否已存在，已存在则跳过（避免重复执行报错）。
-- Flyway 仅对未应用过的版本执行一次；此处再兜底保证可重复跑。
-- =====================================================

SET @exist_article = (SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'blog_article' AND index_name = 'idx_article_status_publish');
SET @sql_article = IF(@exist_article = 0,
    'CREATE INDEX idx_article_status_publish ON blog_article (status, publish_time)',
    'SELECT 1');
PREPARE stmt_article FROM @sql_article;
EXECUTE stmt_article;
DEALLOCATE PREPARE stmt_article;

SET @exist_lc = (SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'blog_like_collect' AND index_name = 'idx_like_collect_article_type');
SET @sql_lc = IF(@exist_lc = 0,
    'CREATE INDEX idx_like_collect_article_type ON blog_like_collect (article_id, type)',
    'SELECT 1');
PREPARE stmt_lc FROM @sql_lc;
EXECUTE stmt_lc;
DEALLOCATE PREPARE stmt_lc;
