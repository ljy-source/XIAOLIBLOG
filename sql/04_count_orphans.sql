SELECT 'orphan_comments' AS metric, COUNT(*) AS value
FROM blog_comment c
WHERE NOT EXISTS (SELECT 1 FROM blog_article a WHERE a.id = c.article_id);

SELECT 'total_comments' AS metric, COUNT(*) AS value
FROM blog_comment;

SELECT 'orphan_likes' AS metric, COUNT(*) AS value
FROM blog_comment_like cl
WHERE NOT EXISTS (SELECT 1 FROM blog_comment c WHERE c.id = cl.comment_id);
