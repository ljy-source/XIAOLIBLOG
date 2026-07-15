package com.blog.modules.comment.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.exception.BizException;
import com.blog.common.result.PageResult;
import com.blog.modules.comment.entity.Comment;
import com.blog.modules.comment.entity.CommentReport;
import com.blog.modules.comment.mapper.CommentMapper;
import com.blog.modules.comment.mapper.CommentReportMapper;
import com.blog.modules.comment.service.CommentReportService;
import com.blog.modules.comment.vo.CommentReportVO;
import com.blog.modules.user.entity.User;
import com.blog.modules.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CommentReportServiceImpl implements CommentReportService {

    private final CommentReportMapper reportMapper;
    private final CommentMapper commentMapper;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public void report(Long commentId, Long userId, String reason) {
        Comment c = commentMapper.selectById(commentId);
        if (c == null) throw BizException.notFound("评论不存在");
        CommentReport r = new CommentReport();
        r.setCommentId(commentId);
        r.setUserId(userId);
        r.setReason(StrUtil.isBlank(reason) ? "未填写理由" : reason.trim());
        r.setStatus(0);
        reportMapper.insert(r);
    }

    @Override
    public PageResult<CommentReportVO> pageReports(long pageNum, long pageSize, Integer status) {
        Page<CommentReport> page = new Page<>(pageNum, pageSize);
        page.addOrder(OrderItem.desc("create_time"));
        reportMapper.selectPage(page, new LambdaQueryWrapper<CommentReport>()
                .eq(status != null, CommentReport::getStatus, status));
        List<CommentReportVO> list = new ArrayList<>();
        for (CommentReport r : page.getRecords()) {
            CommentReportVO vo = new CommentReportVO();
            BeanUtil.copyProperties(r, vo);
            Comment c = commentMapper.selectById(r.getCommentId());
            if (c != null) {
                String content = c.getContent();
                vo.setCommentContent(content != null && content.length() > 80 ? content.substring(0, 80) + "…" : content);
            }
            if (r.getUserId() != null) {
                User u = userMapper.selectById(r.getUserId());
                if (u != null) vo.setReporterName(u.getNickname() != null ? u.getNickname() : u.getUsername());
            }
            list.add(vo);
        }
        return new PageResult<>(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    @Transactional
    public void handle(Long id, Integer status) {
        CommentReport r = reportMapper.selectById(id);
        if (r == null) throw BizException.notFound("举报不存在");
        r.setStatus(status);
        reportMapper.updateById(r);
    }
}
