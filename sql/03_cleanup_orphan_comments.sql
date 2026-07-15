-- =====================================================
-- Cleanup orphan comments left by deleted posts.
-- Previously deleting a post did not cascade-delete its comments,
-- so those comments remained in blog_comment and still showed up
-- under "My Comments" in the personal center.
-- This removes comments (and their likes) whose article_id no
-- longer exists in blog_article.
-- =====================================================

-- 1) Remove likes of orphan comments first
DELETE cl FROM blog_comment_like cl
INNER JOIN blog_comment c ON c.id = cl.comment_id
WHERE NOT EXISTS (SELECT 1 FROM blog_article a WHERE a.id = c.article_id);

-- 2) Remove the orphan comments themselves
DELETE c FROM blog_comment c
WHERE NOT EXISTS (SELECT 1 FROM blog_article a WHERE a.id = c.article_id);
