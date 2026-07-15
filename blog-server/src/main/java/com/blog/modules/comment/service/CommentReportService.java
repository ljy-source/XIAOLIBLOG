package com.blog.modules.comment.service;

import com.blog.common.result.PageResult;
import com.blog.modules.comment.vo.CommentReportVO;

public interface CommentReportService {

    /** 提交举报（登录用户） */
    void report(Long commentId, Long userId, String reason);

    /** 管理端分页 */
    PageResult<CommentReportVO> pageReports(long pageNum, long pageSize, Integer status);

    /** 管理端处理（1已处理 2已驳回） */
    void handle(Long id, Integer status);
}
