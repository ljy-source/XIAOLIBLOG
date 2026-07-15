INSERT INTO blog_category (name, description, parent_id, sort, article_count)
SELECT v_name, v_desc, v_pid, v_sort, v_cnt FROM (
  SELECT '其他' AS v_name, '未分类/其他' AS v_desc, 0 AS v_pid, 999 AS v_sort, 0 AS v_cnt
) AS t
WHERE NOT EXISTS (SELECT 1 FROM blog_category WHERE name = '其他');
