-- =====================================================
-- V3 补充评论管理端查询缺失的索引
-- 说明：
--   - blog_comment(article_id, status)：管理端评论分页按 (文章,状态) 过滤 + 排序
-- 幂等：通过 information_schema 判断索引是否已存在，已存在则跳过（避免重复执行报错）。
-- 注意：表名使用带前缀的 blog_comment（与 V1 初始化脚本保持一致）。
-- =====================================================

SET @exist_cs = (SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'blog_comment' AND index_name = 'idx_article_status');
SET @sql_cs = IF(@exist_cs = 0,
    'CREATE INDEX idx_article_status ON blog_comment (article_id, status)',
    'SELECT 1');
PREPARE stmt_cs FROM @sql_cs;
EXECUTE stmt_cs;
DEALLOCATE PREPARE stmt_cs;
