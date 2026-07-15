package com.blog.common.constant;

/**
 * 通用常量
 */
public final class CommonConstants {

    private CommonConstants() {
    }

    /** 角色: 1管理员 2普通用户 */
    public static final class Role {
        public static final int ADMIN = 1;
        public static final int USER = 2;
        private Role() {}
    }

    /** 用户状态 */
    public static final class UserStatus {
        public static final int DISABLED = 0;
        public static final int ENABLED = 1;
        private UserStatus() {}
    }

    /** 文章状态: 0草稿 1已发布 2已下架 3待审核 */
    public static final class ArticleStatus {
        public static final int DRAFT = 0;
        public static final int PUBLISHED = 1;
        public static final int OFFLINE = 2;
        public static final int PENDING_REVIEW = 3;
        private ArticleStatus() {}
    }

    /** 文章类型 */
    public static final class ArticleType {
        public static final int TEXT = 0;       // 纯文字
        public static final int IMAGE = 1;      // 图片帖子
        public static final int VIDEO = 2;      // 视频帖子
        private ArticleType() {}
    }

    /** 评论状态 */
    public static final class CommentStatus {
        public static final int PENDING = 0;
        public static final int APPROVED = 1;
        public static final int BLOCKED = 2;
        private CommentStatus() {}
    }

    /** 点赞收藏类型 */
    public static final class LikeCollectType {
        public static final int LIKE = 1;
        public static final int COLLECT = 2;
        private LikeCollectType() {}
    }

    /** 通知类型 */
    public static final class NotifyType {
        public static final int COMMENT_REPLY = 1;   // 评论被回复
        public static final int ARTICLE_COMMENT = 2;  // 文章被评论
        public static final int ARTICLE_LIKE = 3;     // 文章被点赞
        public static final int FOLLOW = 4;          // 被关注
        public static final int ARTICLE_UNLIKE = 5;   // 文章被取消点赞
        public static final int FOLLOW_CANCEL = 6;    // 被取消关注
        public static final int COMMENT_DELETED = 7;  // 评论被删除
        private NotifyType() {}
    }

    /** 缓存 key */
    public static final class CacheKey {
        public static final String PREFIX = "blog:";
        public static final String ARTICLE_HOT = "blog:article:hot";
        public static final String ARTICLE_DETAIL = "blog:article:detail:";
        public static final String ARTICLE_VIEW = "blog:article:view:";
        public static final String CATEGORY_LIST = "blog:category:list";
        public static final String TAG_LIST = "blog:tag:list";
        public static final String DASHBOARD = "blog:dashboard";
        public static final String JWT_BLACKLIST = "blog:jwt:blacklist:";
        public static final String LOGIN_FAIL_COUNT = "blog:login:fail:";
        public static final String RATE_LIMIT = "blog:rate:";
        public static final String REFRESH_TOKEN = "blog:refresh:";
        private CacheKey() {}
    }

    /** API 路径前缀 */
    public static final class ApiPath {
        public static final String PUBLIC_PREFIX = "/api/v1";
        public static final String ADMIN_PREFIX = "/api/v1/admin";
        public static final String AUTH = "/api/v1/auth";
        private ApiPath() {}
    }
}
