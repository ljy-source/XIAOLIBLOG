package com.blog.modules.notification.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.result.PageResult;
import com.blog.modules.notification.entity.Notification;
import com.blog.modules.notification.mapper.NotificationMapper;
import com.blog.modules.notification.service.NotificationService;
import com.blog.modules.notification.vo.NotificationVO;
import com.blog.modules.site.service.SiteService;
import com.blog.modules.user.entity.User;
import com.blog.modules.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 通知服务：站内信 + 可选邮件通知
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationMapper notificationMapper;
    private final UserMapper userMapper;
    private final SiteService siteService;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Override
    public Long notify(Long userId, int type, String title, String content, Long relatedId, Long relatedUserId) {
        if (userId == null) return null;
        // 不给自己发通知
        if (relatedUserId != null && relatedUserId.equals(userId)) return null;

        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title);
        n.setContent(content);
        n.setRelatedId(relatedId);
        n.setRelatedUserId(relatedUserId);
        n.setIsRead(0);
        notificationMapper.insert(n);

        sendEmailIfEnabled(n);
        return n.getId();
    }

    @Override
    public PageResult<NotificationVO> pageByUser(Long userId, long pageNum, long pageSize) {
        Page<Notification> page = new Page<>(pageNum, pageSize);
        page.addOrder(OrderItem.desc("create_time"));
        notificationMapper.selectPage(page, new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId));
        List<NotificationVO> list = new ArrayList<>();
        for (Notification n : page.getRecords()) {
            list.add(toVO(n));
        }
        return new PageResult<>(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public long unreadCount(Long userId) {
        return notificationMapper.selectCount(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, 0));
    }

    @Override
    public void markRead(Long id, Long userId) {
        Notification n = notificationMapper.selectById(id);
        if (n == null || !n.getUserId().equals(userId)) return;
        n.setIsRead(1);
        notificationMapper.updateById(n);
    }

    @Override
    public void markAllRead(Long userId) {
        notificationMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .set(Notification::getIsRead, 1));
    }

    @Override
    public void delete(Long id, Long userId) {
        Notification n = notificationMapper.selectById(id);
        if (n == null || !n.getUserId().equals(userId)) return;
        notificationMapper.deleteById(id);
    }

    private NotificationVO toVO(Notification n) {
        NotificationVO vo = new NotificationVO();
        BeanUtil.copyProperties(n, vo);
        if (n.getRelatedUserId() != null) {
            User u = userMapper.selectById(n.getRelatedUserId());
            if (u != null) {
                vo.setActorName(u.getNickname() != null ? u.getNickname() : u.getUsername());
                vo.setActorAvatar(u.getAvatar());
            }
        }
        return vo;
    }

    /** 可选邮件通知（配置开启且 SMTP 可用时发送，任何异常仅记录不阻断主流程） */
    private void sendEmailIfEnabled(Notification n) {
        try {
            Map<String, String> cfg = siteService.getConfigMap();
            if (!"1".equals(cfg.get("notification.email.enabled"))) return;
            JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
            if (mailSender == null) return;
            User u = userMapper.selectById(n.getUserId());
            if (u == null || u.getEmail() == null) return;

            String siteName = cfg.getOrDefault("site.name", "小李日记");
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(cfg.getOrDefault("site.mail.from", "noreply@example.com"));
            msg.setTo(u.getEmail());
            msg.setSubject("【" + siteName + "】" + n.getTitle());
            msg.setText((n.getContent() != null ? n.getContent() : "") + "\n\n---\n" + siteName);
            mailSender.send(msg);
        } catch (Exception e) {
            log.warn("通知邮件发送失败(已忽略): {}", e.getMessage());
        }
    }
}
