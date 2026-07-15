package com.blog.modules.comment.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.exception.BizException;
import com.blog.common.result.PageResult;
import com.blog.common.util.MarkdownUtil;
import com.blog.modules.article.entity.Article;
import com.blog.modules.article.mapper.ArticleMapper;
import com.blog.modules.comment.dto.CommentSaveDTO;
import com.blog.modules.comment.entity.Comment;
import com.blog.modules.comment.entity.CommentLike;
import com.blog.modules.comment.mapper.CommentLikeMapper;
import com.blog.modules.comment.mapper.CommentMapper;
import com.blog.modules.comment.service.CommentService;
import com.blog.modules.comment.vo.CommentVO;
import com.blog.modules.notification.service.NotificationService;
import com.blog.modules.site.service.SiteService;
import com.blog.modules.user.entity.User;
import com.blog.modules.user.mapper.UserMapper;
import com.blog.modules.user.service.UserService;
import com.blog.security.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private final CommentMapper commentMapper;
    private final CommentLikeMapper commentLikeMapper;
    private final ArticleMapper articleMapper;
    private final UserMapper userMapper;
    private final UserService userService;
    private final SiteService siteService;
    private final NotificationService notificationService;
    private final StringRedisTemplate redisTemplate;

    @Override
    @Transactional
    public CommentVO create(CommentSaveDTO dto, Long currentUserId, String ip) {
        Article a = articleMapper.selectById(dto.getArticleId());
        if (a == null || a.getStatus() != 1) {
            throw BizException.notFound("文章不存在或未发布");
        }
        Comment c = new Comment();
        c.setArticleId(dto.getArticleId());
        String rawContent = MarkdownUtil.sanitizeComment(dto.getContent());
        // 评论内容安全：命中敏感词自动打码（配置 comment.sensitive_words，逗号分隔）
        c.setContent(maskSensitiveWords(rawContent));
        c.setEmail(dto.getEmail());
        c.setWebsite(dto.getWebsite());
        c.setParentId(dto.getParentId() == null ? 0L : dto.getParentId());
        c.setReplyUserId(dto.getReplyUserId());
        c.setReplyNickname(dto.getReplyNickname());
        c.setIp(ip);

        // 读取站点评论配置：审核开关（comment.audit）与是否允许游客（comment.allow_guest）
        Map<String, String> siteCfg = siteService.getConfigMap();
        boolean auditEnabled = "1".equals(siteCfg.get("comment.audit"));
        boolean allowGuest = !"0".equals(siteCfg.get("comment.allow_guest"));

        if (currentUserId != null) {
            c.setUserId(currentUserId);
            User u = userService.getById(currentUserId);
            if (u != null) {
                c.setNickname(u.getNickname() != null ? u.getNickname() : u.getUsername());
                c.setEmail(u.getEmail());
            } else {
                c.setNickname(dto.getNickname() != null ? dto.getNickname() : "用户" + currentUserId);
            }
            // 审核开启时所有评论进入待审核（status=0），关闭时直接通过
            c.setStatus(auditEnabled ? 0 : 1);
        } else {
            if (!allowGuest) {
                throw BizException.badRequest("暂未开放游客评论");
            }
            // 游客评论 - nickname 必填
            String nick = dto.getNickname();
            if (StrUtil.isBlank(nick)) {
                throw BizException.badRequest("游客请填写昵称");
            }
            if (nick.length() > 30) {
                throw BizException.badRequest("昵称不能超过 30 个字符");
            }
            c.setNickname(nick.trim());
            // 审核开启时游客评论进入待审核，关闭时直接通过
            c.setStatus(auditEnabled ? 0 : 1);
        }

        commentMapper.insert(c);

        // 文章评论数 +1
        articleMapper.update(null, new LambdaUpdateWrapper<Article>()
                .eq(Article::getId, dto.getArticleId())
                .setSql("comment_count = comment_count + 1"));

        // 互动通知（站内信 + 可选邮件）
        sendCommentNotifications(a, c, currentUserId);

        CommentVO vo = toVO(c);
        // 头像
        if (currentUserId != null) {
            User u = userService.getById(currentUserId);
            if (u != null) vo.setAvatar(u.getAvatar());
        }
        return vo;
    }

    @Override
    public List<CommentVO> listByArticle(Long articleId) {
        List<Comment> all = commentMapper.selectList(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getArticleId, articleId)
                .eq(Comment::getStatus, 1)
                .orderByAsc(Comment::getCreateTime));
        if (all.isEmpty()) return Collections.emptyList();
        // 批量取作者头像（消除逐评论 N+1）
        Map<Long, String> avatarMap = new LinkedHashMap<>();
        List<Long> uidList = all.stream().map(Comment::getUserId)
                .filter(java.util.Objects::nonNull).distinct().collect(Collectors.toList());
        if (!uidList.isEmpty()) {
            List<User> users = userMapper.selectBatchIds(uidList);
            for (User u : users) avatarMap.put(u.getId(), u.getAvatar());
        }
        // 顶层 + 子回复分组
        Map<Long, List<Comment>> topMap = all.stream()
                .filter(c -> c.getParentId() == null || c.getParentId() == 0L)
                .collect(Collectors.groupingBy(Comment::getId, LinkedHashMap::new, Collectors.toList()));
        Map<Long, List<Comment>> childMap = all.stream()
                .filter(c -> c.getParentId() != null && c.getParentId() > 0L)
                .collect(Collectors.groupingBy(Comment::getParentId));

        List<CommentVO> result = new ArrayList<>();
        for (Comment top : all.stream().filter(c -> c.getParentId() == null || c.getParentId() == 0L)
                .collect(Collectors.toList())) {
            CommentVO vo = toVO(top);
            if (top.getUserId() != null) vo.setAvatar(avatarMap.get(top.getUserId()));
            List<Comment> children = childMap.getOrDefault(top.getId(), Collections.emptyList());
            vo.setChildren(children.stream().map(child -> {
                CommentVO cv = toVO(child);
                if (child.getUserId() != null) cv.setAvatar(avatarMap.get(child.getUserId()));
                return cv;
            }).collect(Collectors.toList()));
            result.add(vo);
        }
        return result;
    }

    /** 分页查顶层评论 + 批量取子回复 + 批量头像（消除 N+1） */
    @Override
    public PageResult<CommentVO> pageByArticle(Long articleId, long pageNum, long pageSize) {
        // 1) 分页查顶层评论
        Page<Comment> topPage = commentMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<Comment>()
                        .eq(Comment::getArticleId, articleId)
                        .eq(Comment::getStatus, 1)
                        .eq(Comment::getParentId, 0L)
                        .orderByAsc(Comment::getCreateTime));
        if (topPage.getRecords().isEmpty()) {
            return new PageResult<>(Collections.emptyList(), topPage.getTotal(), topPage.getCurrent(), topPage.getSize());
        }

        // 2) 收集所有顶层评论的 ID
        List<Long> topIds = topPage.getRecords().stream().map(Comment::getId).collect(Collectors.toList());

        // 3) 批量查所有子回复
        List<Comment> allChildren = commentMapper.selectList(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getArticleId, articleId)
                .eq(Comment::getStatus, 1)
                .in(Comment::getParentId, topIds)
                .orderByAsc(Comment::getCreateTime));
        Map<Long, List<Comment>> childMap = allChildren.stream()
                .collect(Collectors.groupingBy(Comment::getParentId));

        // 4) 批量取头像：收集所有涉及的 userId，一次性查全部
        List<Long> allUserIds = new ArrayList<>();
        for (Comment c : topPage.getRecords()) {
            if (c.getUserId() != null && !allUserIds.contains(c.getUserId())) allUserIds.add(c.getUserId());
        }
        for (Comment c : allChildren) {
            if (c.getUserId() != null && !allUserIds.contains(c.getUserId())) allUserIds.add(c.getUserId());
        }
        Map<Long, String> avatarMap = new LinkedHashMap<>();
        if (!allUserIds.isEmpty()) {
            List<User> users = userMapper.selectBatchIds(allUserIds);
            for (User u : users) {
                avatarMap.put(u.getId(), u.getAvatar());
            }
        }

        // 5) 组装 CommentVO
        List<CommentVO> voList = new ArrayList<>();
        for (Comment top : topPage.getRecords()) {
            CommentVO vo = toVO(top);
            if (top.getUserId() != null) vo.setAvatar(avatarMap.get(top.getUserId()));
            List<Comment> children = childMap.getOrDefault(top.getId(), Collections.emptyList());
            vo.setChildren(children.stream().map(child -> {
                CommentVO cv = toVO(child);
                if (child.getUserId() != null) cv.setAvatar(avatarMap.get(child.getUserId()));
                return cv;
            }).collect(Collectors.toList()));
            voList.add(vo);
        }
        return new PageResult<>(voList, topPage.getTotal(), topPage.getCurrent(), topPage.getSize());
    }

    @Override
    public PageResult<Comment> pageAdmin(long pageNum, long pageSize, Long articleId, Integer status, String keyword) {
        Page<Comment> page = commentMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<Comment>()
                        .eq(articleId != null, Comment::getArticleId, articleId)
                        .eq(status != null, Comment::getStatus, status)
                        .and(StrUtil.isNotBlank(keyword), w -> w
                                .like(Comment::getNickname, keyword)
                                .or().like(Comment::getContent, keyword))
                        .orderByDesc(Comment::getCreateTime));
        return new PageResult<>(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        Comment c = commentMapper.selectById(id);
        if (c == null) throw BizException.notFound("评论不存在");
        c.setStatus(status);
        commentMapper.updateById(c);
        if (status == 2) {
            // 屏蔽, 减少文章评论数
            articleMapper.update(null, new LambdaUpdateWrapper<Article>()
                    .eq(Article::getId, c.getArticleId())
                    .setSql("comment_count = IF(comment_count > 0, comment_count - 1, 0)"));
        }
    }

    @Override
    @Transactional
    public void delete(Long id, Long currentUserId, boolean isAdmin) {
        Comment c = commentMapper.selectById(id);
        if (c == null) throw BizException.notFound("评论不存在");
        if (!isAdmin) {
            boolean isOwner = c.getUserId() != null && c.getUserId().equals(currentUserId);
            // 文章作者也可删除自己帖子下的任何评论（内容自治）
            boolean isArticleAuthor = false;
            Article article = articleMapper.selectById(c.getArticleId());
            if (article != null && article.getUserId() != null && article.getUserId().equals(currentUserId)) {
                isArticleAuthor = true;
            }
            if (!isOwner && !isArticleAuthor) {
                throw BizException.forbidden("无权删除");
            }
        }
        commentMapper.deleteById(id);
        if (c.getStatus() != null && c.getStatus() == 1) {
            articleMapper.update(null, new LambdaUpdateWrapper<Article>()
                    .eq(Article::getId, c.getArticleId())
                    .setSql("comment_count = IF(comment_count > 0, comment_count - 1, 0)"));
        }
        // 评论被他人删除时通知评论作者（自己删自己的评论不发通知）
        if (c.getUserId() != null && currentUserId != null && !c.getUserId().equals(currentUserId)) {
            try {
                Article article = articleMapper.selectById(c.getArticleId());
                String title = article != null ? truncate(article.getTitle(), 20) : "";
                notificationService.notify(c.getUserId(),
                        com.blog.common.constant.CommonConstants.NotifyType.COMMENT_DELETED,
                        "你的评论已被删除",
                        "你在《" + title + "》下的评论已被删除",
                        c.getArticleId(), currentUserId);
            } catch (Exception e) {
                log.warn("评论删除通知发送失败(已忽略): {}", e.getMessage());
            }
        }
    }

    @Override
    @Transactional
    public void deleteByArticle(Long articleId) {
        // 先删除该文章评论的点赞记录，避免留下孤立数据
        List<Long> commentIds = commentMapper.selectList(new LambdaQueryWrapper<Comment>()
                        .eq(Comment::getArticleId, articleId))
                .stream().map(Comment::getId).collect(Collectors.toList());
        if (!commentIds.isEmpty()) {
            commentLikeMapper.delete(new LambdaQueryWrapper<CommentLike>()
                    .in(CommentLike::getCommentId, commentIds));
        }
        // 再删除该文章下的全部评论
        commentMapper.delete(new LambdaQueryWrapper<Comment>().eq(Comment::getArticleId, articleId));
    }

    @Override
    @Transactional
    public boolean toggleLike(Long commentId, Long userId) {
        Comment c = commentMapper.selectById(commentId);
        if (c == null) throw BizException.notFound("评论不存在");
        CommentLike existing = commentLikeMapper.selectOne(new LambdaQueryWrapper<CommentLike>()
                .eq(CommentLike::getCommentId, commentId)
                .eq(CommentLike::getUserId, userId));
        if (existing != null) {
            commentLikeMapper.deleteById(existing);
            commentMapper.update(null, new LambdaUpdateWrapper<Comment>()
                    .eq(Comment::getId, commentId)
                    .setSql("like_count = IF(like_count > 0, like_count - 1, 0)"));
            return false;
        } else {
            CommentLike cl = new CommentLike();
            cl.setCommentId(commentId);
            cl.setUserId(userId);
            commentLikeMapper.insert(cl);
            commentMapper.update(null, new LambdaUpdateWrapper<Comment>()
                    .eq(Comment::getId, commentId)
                    .setSql("like_count = like_count + 1"));
            return true;
        }
    }

    private CommentVO toVO(Comment c) {
        if (c == null) return null;
        CommentVO v = new CommentVO();
        BeanUtil.copyProperties(c, v, "children");
        if (v.getEmail() != null) {
            // 邮箱脱敏
            int at = v.getEmail().indexOf('@');
            if (at > 2) {
                v.setEmail(v.getEmail().substring(0, 2) + "***" + v.getEmail().substring(at));
            }
        }
        return v;
    }

    /** 命中站点配置的敏感词则替换为 **（大小写不敏感，保留原文长度感） */
    private String maskSensitiveWords(String content) {
        if (StrUtil.isBlank(content)) return content;
        try {
            Map<String, String> cfg = siteService.getConfigMap();
            String words = cfg.get("comment.sensitive_words");
            if (StrUtil.isBlank(words)) return content;
            String result = content;
            for (String raw : words.split(",")) {
                String w = raw.trim();
                if (w.isEmpty()) continue;
                // 转义正则元字符，避免词中含特殊符号报错
                String quoted = java.util.regex.Pattern.quote(w);
                result = result.replaceAll("(?i)" + quoted, "**");
            }
            return result;
        } catch (Exception e) {
            return content;
        }
    }

    /** 评论产生后发送站内通知：① 被回复者 ② 文章作者 */
    private void sendCommentNotifications(Article article, Comment comment, Long currentUserId) {
        try {
            String actorName = comment.getNickname() != null ? comment.getNickname() : "有人";
            String snippet = "「" + actorName + "：" + truncate(comment.getContent(), 40) + "」";
            // 1) 回复别人 → 通知被回复者
            if (comment.getParentId() != null && comment.getParentId() > 0
                    && comment.getReplyUserId() != null && !comment.getReplyUserId().equals(currentUserId)) {
                notificationService.notify(comment.getReplyUserId(),
                        com.blog.common.constant.CommonConstants.NotifyType.COMMENT_REPLY,
                        "有人回复了你的评论", snippet, article.getId(), currentUserId);
            }
            // 2) 文章被评论 → 通知作者（排除自己评自己）
            if (article.getUserId() != null && !article.getUserId().equals(currentUserId)) {
                notificationService.notify(article.getUserId(),
                        com.blog.common.constant.CommonConstants.NotifyType.ARTICLE_COMMENT,
                        "你的文章《" + truncate(article.getTitle(), 20) + "》收到新评论", snippet, article.getId(), currentUserId);
            }
        } catch (Exception e) {
            log.warn("评论通知发送失败(已忽略): {}", e.getMessage());
        }
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max) + "…" : s;
    }
}
