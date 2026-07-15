-- =====================================================
-- 示例数据(可选, 用于联调测试)
-- =====================================================
USE blog_system;

-- 示例文章
INSERT INTO blog_article (title, summary, content, html_content, category_id, user_id, status, is_top, is_featured, view_count, like_count, comment_count, publish_time)
VALUES
('Spring Boot 3 入门指南',
 '本文介绍 Spring Boot 3 的核心特性与快速上手。',
 '# Spring Boot 3 入门\n\nSpring Boot 3 基于 **Spring 6** 与 **Jakarta EE 9+**, 需要 **JDK 17+**。\n\n## 特性\n- 自动化配置\n- 内嵌服务器\n- 起步依赖\n- Actuator 监控',
 '<h1>Spring Boot 3 入门</h1><p>Spring Boot 3 基于 <strong>Spring 6</strong> 与 <strong>Jakarta EE 9+</strong>。</p>',
 1, 1, 1, 1, 1, 128, 23, 2, NOW()),

('Vue 3 Composition API 实战',
 '深入理解 Composition API 的设计理念与最佳实践。',
 '# Vue 3 Composition API\n\n`setup` 是 Composition API 的入口。\n\n```js\nimport { ref, computed } from ''vue''\nconst count = ref(0)\nconst double = computed(() => count.value * 2)\n```',
 '<h1>Vue 3 Composition API</h1>',
 2, 1, 1, 0, 1, 96, 15, 1, NOW()),

('MySQL 索引优化实战',
 '从慢查询到 EXPLAIN, 一文读懂 MySQL 索引。',
 '# MySQL 索引\n\n索引是数据库性能的核心。\n## B+Tree 索引\n...',
 '<h1>MySQL 索引</h1>',
 3, 1, 1, 0, 0, 64, 8, 0, NOW());

-- 关联文章与标签
INSERT INTO blog_article_tag (article_id, tag_id) VALUES (1,1), (1,5), (2,2), (2,6), (3,3);

-- 示例评论
INSERT INTO blog_comment (article_id, user_id, nickname, email, content, status, like_count) VALUES
(1, 2, '测试用户', 'user@blog.com', '好文, 学到了!', 1, 3),
(1, NULL, '游客小明', 'guest@x.com', '期待后续更新', 1, 1);
