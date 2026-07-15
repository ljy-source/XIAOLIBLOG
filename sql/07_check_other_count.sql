SELECT id, name, article_count FROM blog_category WHERE name = '其他';
SELECT COUNT(*) AS real_articles FROM blog_article WHERE category_id = 5 AND deleted = 0;
