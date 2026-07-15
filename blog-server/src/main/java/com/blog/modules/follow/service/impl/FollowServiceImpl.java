package com.blog.modules.follow.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.exception.BizException;
import com.blog.common.result.PageResult;
import com.blog.modules.follow.entity.Follow;
import com.blog.modules.follow.mapper.FollowMapper;
import com.blog.modules.follow.service.FollowService;
import com.blog.modules.notification.service.NotificationService;
import com.blog.modules.user.entity.User;
import com.blog.modules.user.mapper.UserMapper;
import com.blog.modules.user.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FollowServiceImpl implements FollowService {

    private final FollowMapper followMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public boolean toggle(Long userId, Long authorId) {
        if (authorId == null) throw BizException.badRequest("作者ID不能为空");
        if (authorId.equals(userId)) throw BizException.badRequest("不能关注自己");

        LambdaQueryWrapper<Follow> qw = new LambdaQueryWrapper<Follow>()
                .eq(Follow::getUserId, userId)
                .eq(Follow::getAuthorId, authorId);
        Follow existing = followMapper.selectOne(qw);
        if (existing != null) {
            followMapper.deleteById(existing.getId());
            // 取消关注，给被关注作者发通知（不通知自己已在 notify 内部兜底）
            try {
                User author = userMapper.selectById(authorId);
                User follower = userMapper.selectById(userId);
                String followerName = follower != null ? (follower.getNickname() != null ? follower.getNickname() : follower.getUsername()) : "有人";
                notificationService.notify(authorId,
                        com.blog.common.constant.CommonConstants.NotifyType.FOLLOW_CANCEL,
                        "有人取消了对你的关注",
                        followerName + " 取消了对你的关注",
                        authorId, userId);
            } catch (Exception e) {
                // ignore
            }
            return false;
        }
        Follow f = new Follow();
        f.setUserId(userId);
        f.setAuthorId(authorId);
        followMapper.insert(f);
        // 关注成功，给被关注作者发一条通知（不通知自己已在 notify 内部兜底）
        User author = userMapper.selectById(authorId);
        notificationService.notify(authorId,
                com.blog.common.constant.CommonConstants.NotifyType.FOLLOW,
                "有人关注了你",
                (author != null ? (author.getNickname() != null ? author.getNickname() : author.getUsername()) : "有人") + " 关注了你",
                authorId, userId);
        return true;
    }

    @Override
    public boolean isFollowing(Long userId, Long authorId) {
        if (userId == null || authorId == null) return false;
        return followMapper.selectCount(new LambdaQueryWrapper<Follow>()
                .eq(Follow::getUserId, userId)
                .eq(Follow::getAuthorId, authorId)) > 0;
    }

    @Override
    public long followerCount(Long authorId) {
        return followMapper.selectCount(new LambdaQueryWrapper<Follow>().eq(Follow::getAuthorId, authorId));
    }

    @Override
    public long followingCount(Long userId) {
        return followMapper.selectCount(new LambdaQueryWrapper<Follow>().eq(Follow::getUserId, userId));
    }

    @Override
    public PageResult<UserVO> listFollowers(Long authorId, long pageNum, long pageSize) {
        Page<Follow> page = new Page<>(pageNum, pageSize);
        page.addOrder(OrderItem.desc("create_time"));
        followMapper.selectPage(page, new LambdaQueryWrapper<Follow>().eq(Follow::getAuthorId, authorId));
        // 粉丝列表：展示关注者（user_id）
        return toUserPage(page, true);
    }

    @Override
    public PageResult<UserVO> listFollowing(Long userId, long pageNum, long pageSize) {
        Page<Follow> page = new Page<>(pageNum, pageSize);
        page.addOrder(OrderItem.desc("create_time"));
        followMapper.selectPage(page, new LambdaQueryWrapper<Follow>().eq(Follow::getUserId, userId));
        // 关注列表：展示被关注者（author_id）
        return toUserPage(page, false);
    }

    /** pickUserId=true 取 user_id（粉丝），否则取 author_id（关注的人） */
    private PageResult<UserVO> toUserPage(Page<Follow> page, boolean pickUserId) {
        List<Long> ids = page.getRecords().stream()
                .map(f -> pickUserId ? f.getUserId() : f.getAuthorId())
                .collect(Collectors.toList());
        List<UserVO> list = new ArrayList<>();
        if (!ids.isEmpty()) {
            List<User> users = userMapper.selectBatchIds(ids);
            for (User u : users) {
                UserVO vo = new UserVO();
                BeanUtil.copyProperties(u, vo, "password");
                list.add(vo);
            }
        }
        return new PageResult<>(list, page.getTotal(), page.getCurrent(), page.getSize());
    }
}
