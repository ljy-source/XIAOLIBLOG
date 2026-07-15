package com.blog.modules.user.service;

import com.blog.common.result.PageResult;
import com.blog.modules.user.dto.LoginDTO;
import com.blog.modules.user.dto.RegisterDTO;
import com.blog.modules.user.dto.UpdateProfileDTO;
import com.blog.modules.user.dto.EmailLoginDTO;
import com.blog.modules.user.entity.User;
import com.blog.modules.user.vo.LoginVO;
import com.blog.modules.user.vo.UserVO;

import java.util.List;

public interface UserService {

    LoginVO login(LoginDTO dto, String ip);

    /**
     * 邮箱验证码登录
     */
    LoginVO loginByEmailCode(EmailLoginDTO dto, String ip);

    LoginVO refreshToken(String refreshToken);

    /**
     * 退出登录：将 access token 的 jti 拉黑，并失效该用户的 refresh token。
     *
     * @param jti access token 的 jti
     * @param uid 当前用户 id（用于失效 refresh token 存储），可为 null
     */
    void logout(String jti, Long uid);

    UserVO register(RegisterDTO dto);

    UserVO getProfile(Long userId);

    UserVO updateProfile(Long userId, UpdateProfileDTO dto);

    UserVO updatePassword(Long userId, String oldPwd, String newPwd);

    User getByUsername(String username);

    User getById(Long id);

    User getByEmail(String email);

    PageResult<UserVO> page(long pageNum, long pageSize, String keyword, Integer role, Integer status);

    void adminUpdateStatus(Long userId, Integer status);

    void adminResetPassword(Long userId, String newPassword);

    List<UserVO> listAll();
}
