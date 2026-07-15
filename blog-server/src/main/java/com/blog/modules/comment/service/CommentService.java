package com.blog.modules.comment.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.result.PageResult;
import com.blog.modules.comment.dto.CommentSaveDTO;
import com.blog.modules.comment.entity.Comment;
import com.blog.modules.comment.vo.CommentVO;

import java.util.List;

public interface CommentService {

    CommentVO create(CommentSaveDTO dto, Long currentUserId, String ip);

    List<CommentVO> listByArticle(Long articleId);

    /** 分页查询某文章的顶层评论（parentId=0），每条附带全部子回复 */
    PageResult<CommentVO> pageByArticle(Long articleId, long pageNum, long pageSize);

    PageResult<Comment> pageAdmin(long pageNum, long pageSize, Long articleId, Integer status, String keyword);

    void updateStatus(Long id, Integer status);

    void delete(Long id, Long currentUserId, boolean isAdmin);

    boolean toggleLike(Long commentId, Long userId);

    /**
     * 级联删除某篇文章下的全部评论及其点赞记录。
     * 用于帖子被删除时，避免评论残留在「我的评论」等位置。
     */
    void deleteByArticle(Long articleId);
}
