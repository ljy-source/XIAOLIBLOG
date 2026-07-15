package com.blog.modules.follow.service;

import com.blog.common.result.PageResult;
import com.blog.modules.user.vo.UserVO;

public interface FollowService {

    /** 切换关注状态，返回切换后是否关注 */
    boolean toggle(Long userId, Long authorId);

    boolean isFollowing(Long userId, Long authorId);

    long followerCount(Long authorId);

    long followingCount(Long userId);

    /** 某作者的粉丝列表 */
    PageResult<UserVO> listFollowers(Long authorId, long pageNum, long pageSize);

    /** 当前用户关注的人列表 */
    PageResult<UserVO> listFollowing(Long userId, long pageNum, long pageSize);
}
