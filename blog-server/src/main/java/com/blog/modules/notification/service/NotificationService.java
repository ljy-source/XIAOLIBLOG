package com.blog.modules.notification.service;

import com.blog.common.result.PageResult;
import com.blog.modules.notification.vo.NotificationVO;

public interface NotificationService {

    /**
     * 发送一条站内通知（不通知自己；邮件为可选最佳实践，失败不影响站内通知）
     *
     * @return 通知ID，未发送返回 null
     */
    Long notify(Long userId, int type, String title, String content, Long relatedId, Long relatedUserId);

    /** 当前用户通知分页（按时间倒序） */
    PageResult<NotificationVO> pageByUser(Long userId, long pageNum, long pageSize);

    /** 当前用户未读数量 */
    long unreadCount(Long userId);

    /** 标记单条已读 */
    void markRead(Long id, Long userId);

    /** 全部标记已读 */
    void markAllRead(Long userId);

    /** 删除单条通知（仅接收者本人） */
    void delete(Long id, Long userId);
}
