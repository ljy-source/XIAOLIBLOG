package com.blog.modules.user.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.constant.CommonConstants;
import com.blog.common.exception.BizException;
import com.blog.common.result.PageResult;
import com.blog.common.util.PasswordValidator;
import com.blog.modules.log.entity.LoginLog;
import com.blog.modules.log.service.LogService;
import com.blog.modules.user.dto.EmailLoginDTO;
import com.blog.modules.user.dto.LoginDTO;
import com.blog.modules.user.dto.RegisterDTO;
import com.blog.modules.user.dto.UpdateProfileDTO;
import com.blog.modules.user.entity.User;
import com.blog.modules.user.mapper.UserMapper;
import com.blog.modules.user.service.EmailCodeService;
import com.blog.modules.user.service.UserService;
import com.blog.modules.user.vo.LoginVO;
import com.blog.modules.user.vo.UserVO;
import com.blog.security.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redisTemplate;
    private final LogService logService;
    private final EmailCodeService emailCodeService;

    @Override
    @Transactional
    public LoginVO login(LoginDTO dto, String ip) {
        // 双维度失败计数：username 维度防对单账号爆破，ip 维度防轮换用户名绕过
        String failKey = CommonConstants.CacheKey.LOGIN_FAIL_COUNT + dto.getUsername();
        String ipFailKey = CommonConstants.CacheKey.LOGIN_FAIL_COUNT + "ip:" + (ip != null ? ip : "unknown");
        String failCount = redisTemplate.opsForValue().get(failKey);
        int count = failCount == null ? 0 : Integer.parseInt(failCount);
        String ipFailCount = redisTemplate.opsForValue().get(ipFailKey);
        int ipCount = ipFailCount == null ? 0 : Integer.parseInt(ipFailCount);
        if (count >= 5) {
            logService.recordLoginLog(dto.getUsername(), ip, "登录失败(账号锁定)", 0, "连续失败超过5次");
            throw BizException.rateLimit("登录失败次数过多, 请15分钟后再试");
        }
        if (ipCount >= 20) {
            logService.recordLoginLog(dto.getUsername(), ip, "登录失败(IP锁定)", 0, "该IP失败超过20次");
            throw BizException.rateLimit("该网络登录失败次数过多, 请稍后再试");
        }

        User user = getByUsername(dto.getUsername());
        if (user == null) {
            incrFail(failKey);
            incrFail(ipFailKey);
            logService.recordLoginLog(dto.getUsername(), ip, "登录失败(用户不存在)", 0, null);
            throw BizException.badRequest("用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            logService.recordLoginLog(dto.getUsername(), ip, "登录失败(已禁用)", 0, null);
            throw BizException.forbidden("账号已被禁用");
        }
        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            incrFail(failKey);
            incrFail(ipFailKey);
            logService.recordLoginLog(dto.getUsername(), ip, "登录失败(密码错误)", 0, null);
            throw BizException.badRequest("用户名或密码错误");
        }

        // 成功, 清空该账号的失败计数（IP 维度计数保留，避免同 IP 换号继续爆破）
        redisTemplate.delete(failKey);

        // 更新最后登录
        user.setLastLoginTime(LocalDateTime.now());
        user.setLastLoginIp(ip);
        userMapper.updateById(user);

        // 生成 token
        String access = jwtUtil.generateAccessToken(user.getId(), user.getUsername(), user.getRole());
        String refresh = jwtUtil.generateRefreshToken(user.getId(), user.getUsername());
        // refresh token 的 jti 仅用于后续刷新，应在 DB 事务提交后再写入 Redis，
        // 避免「DB 回滚但 Redis 已写入」导致的状态不一致
        final String refreshTokenToStore = refresh;
        runAfterCommit(() -> storeRefreshToken(user.getId(), refreshTokenToStore));

        logService.recordLoginLog(dto.getUsername(), ip, "登录成功", 1, null);

        LoginVO vo = new LoginVO();
        vo.setAccessToken(access);
        vo.setRefreshToken(refresh);
        vo.setExpiresIn(jwtUtil.getAccessExpireSeconds());
        vo.setUser(toVO(user));
        return vo;
    }

    private void incrFail(String key) {
        redisTemplate.opsForValue().increment(key);
        redisTemplate.expire(key, Duration.ofMinutes(15));
    }

    /** 记录当前用户有效的 refresh token jti（存为集合，支持多端），TTL 与 refresh 有效期一致 */
    private void storeRefreshToken(Long uid, String refreshJwt) {
        String jti = jwtUtil.getJti(refreshJwt);
        String key = CommonConstants.CacheKey.REFRESH_TOKEN + uid;
        redisTemplate.opsForSet().add(key, jti);
        redisTemplate.expire(key, Duration.ofSeconds(jwtUtil.getRefreshExpireSeconds()));
    }

    /**
     * 若当前存在活动事务，则在事务成功提交后再执行 action；否则立即执行。
     * 用于将 Redis 写入与 DB 事务解耦，避免「DB 回滚但 Redis 已写入」的不一致。
     */
    private void runAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    @Override
    @Transactional
    public LoginVO loginByEmailCode(EmailLoginDTO dto, String ip) {
        // 校验验证码
        if (!emailCodeService.verifyCode(dto.getEmail(), "login", dto.getCode())) {
            logService.recordLoginLog(dto.getEmail(), ip, "登录失败(验证码错误)", 0, null);
            throw BizException.badRequest("验证码错误或已过期");
        }

        // 查找用户
        User user = getByEmail(dto.getEmail());
        if (user == null) {
            logService.recordLoginLog(dto.getEmail(), ip, "登录失败(邮箱未注册)", 0, null);
            throw BizException.badRequest("该邮箱未注册");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            logService.recordLoginLog(user.getUsername(), ip, "登录失败(已禁用)", 0, null);
            throw BizException.forbidden("账号已被禁用");
        }

        // 验证成功，删除验证码
        emailCodeService.deleteCode(dto.getEmail(), "login");

        // 更新最后登录
        user.setLastLoginTime(LocalDateTime.now());
        user.setLastLoginIp(ip);
        userMapper.updateById(user);

        // 生成 token
        String access = jwtUtil.generateAccessToken(user.getId(), user.getUsername(), user.getRole());
        String refresh = jwtUtil.generateRefreshToken(user.getId(), user.getUsername());
        final String emailRefreshTokenToStore = refresh;
        runAfterCommit(() -> storeRefreshToken(user.getId(), emailRefreshTokenToStore));

        logService.recordLoginLog(user.getUsername(), ip, "登录成功(邮箱验证码)", 1, null);

        LoginVO vo = new LoginVO();
        vo.setAccessToken(access);
        vo.setRefreshToken(refresh);
        vo.setExpiresIn(jwtUtil.getAccessExpireSeconds());
        vo.setUser(toVO(user));
        return vo;
    }

    @Override
    public LoginVO refreshToken(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw BizException.unauthorized("refreshToken 不能为空");
        }
        try {
            Claims claims = jwtUtil.parse(refreshToken);
            if (!"refresh".equals(claims.get("type"))) {
                throw BizException.unauthorized("非 refresh token");
            }
            Long uid = claims.get("uid", Long.class);
            User user = getById(uid);
            if (user == null) {
                throw BizException.unauthorized("用户不存在");
            }
            // 校验 refresh token 是否仍有效（被登出后旧 token 会失效）
            String refreshKey = CommonConstants.CacheKey.REFRESH_TOKEN + uid;
            if (!Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(refreshKey, claims.getId()))) {
                throw BizException.unauthorized("refresh token 已失效，请重新登录");
            }
            String access = jwtUtil.generateAccessToken(user.getId(), user.getUsername(), user.getRole());
            String newRefresh = jwtUtil.generateRefreshToken(user.getId(), user.getUsername());
            storeRefreshToken(uid, newRefresh);
            redisTemplate.opsForSet().remove(refreshKey, claims.getId());
            LoginVO vo = new LoginVO();
            vo.setAccessToken(access);
            vo.setRefreshToken(newRefresh);
            vo.setExpiresIn(jwtUtil.getAccessExpireSeconds());
            vo.setUser(toVO(user));
            return vo;
        } catch (JwtException ex) {
            throw BizException.unauthorized("refreshToken 无效，请重新登录");
        }
    }

    @Override
    public void logout(String jti, Long uid) {
        if (jti != null && !jti.isBlank()) {
            // 把当前 access token 的 jti 拉黑，防止泄露后被继续利用
            redisTemplate.opsForValue().set(CommonConstants.CacheKey.JWT_BLACKLIST + jti,
                    "1", Duration.ofSeconds(jwtUtil.getAccessExpireSeconds()));
        }
        // 失效该用户当前有效的 refresh token（登出即吊销刷新能力）
        if (uid != null) {
            redisTemplate.delete(CommonConstants.CacheKey.REFRESH_TOKEN + uid);
        }
    }

    @Override
    @Transactional
    public UserVO register(RegisterDTO dto) {
        // 校验密码复杂度（在加密前校验明文密码）
        PasswordValidator.validate(dto.getPassword());

        // 校验邮箱验证码
        if (!emailCodeService.verifyCode(dto.getEmail(), "register", dto.getEmailCode())) {
            throw BizException.badRequest("验证码错误或已过期");
        }

        if (getByUsername(dto.getUsername()) != null) {
            throw BizException.badRequest("用户名已存在");
        }

        // 邮箱现在是必填项，检查是否已被使用
        LambdaQueryWrapper<User> qw = new LambdaQueryWrapper<>();
        qw.eq(User::getEmail, dto.getEmail());
        if (userMapper.selectCount(qw) > 0) {
            throw BizException.badRequest("邮箱已被使用");
        }

        // 验证成功，删除验证码
        emailCodeService.deleteCode(dto.getEmail(), "register");

        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setNickname(dto.getNickname());
        user.setEmail(dto.getEmail());
        user.setRole(CommonConstants.Role.USER);
        user.setStatus(CommonConstants.UserStatus.ENABLED);
        // 头像由前端 defaultAvatar 提供（API 域名 dicebear 在国内被墙）
        user.setAvatar("");
        userMapper.insert(user);
        return toVO(user);
    }

    @Override
    public UserVO getProfile(Long userId) {
        User user = getById(userId);
        if (user == null) {
            throw BizException.notFound("用户不存在");
        }
        return toVO(user);
    }

    @Override
    public UserVO updateProfile(Long userId, UpdateProfileDTO dto) {
        User user = getById(userId);
        if (user == null) {
            throw BizException.notFound("用户不存在");
        }
        if (StrUtil.isNotBlank(dto.getNickname())) {
            user.setNickname(dto.getNickname());
        }
        if (StrUtil.isNotBlank(dto.getAvatar())) {
            user.setAvatar(dto.getAvatar());
        }
        if (StrUtil.isNotBlank(dto.getBio())) {
            user.setBio(dto.getBio());
        }
        if (StrUtil.isNotBlank(dto.getEmail()) && !dto.getEmail().equals(user.getEmail())) {
            // 修改邮箱必须校验发往新邮箱的验证码，防止账号被篡改为攻击者邮箱
            if (StrUtil.isBlank(dto.getEmailCode())
                    || !emailCodeService.verifyCode(dto.getEmail(), "update-email", dto.getEmailCode())) {
                throw BizException.badRequest("邮箱验证码错误或已过期");
            }
            user.setEmail(dto.getEmail());
            emailCodeService.deleteCode(dto.getEmail(), "update-email");
        }
        userMapper.updateById(user);
        return toVO(user);
    }

    @Override
    public UserVO updatePassword(Long userId, String oldPwd, String newPwd) {
        User user = getById(userId);
        if (user == null) {
            throw BizException.notFound("用户不存在");
        }
        if (!passwordEncoder.matches(oldPwd, user.getPassword())) {
            throw BizException.badRequest("原密码错误");
        }
        user.setPassword(passwordEncoder.encode(newPwd));
        userMapper.updateById(user);
        return toVO(user);
    }

    @Override
    public User getByUsername(String username) {
        return userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
    }

    @Override
    public User getById(Long id) {
        if (id == null) return null;
        return userMapper.selectById(id);
    }

    @Override
    public User getByEmail(String email) {
        if (email == null || email.isEmpty()) return null;
        return userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getEmail, email));
    }

    @Override
    public PageResult<UserVO> page(long pageNum, long pageSize, String keyword, Integer role, Integer status) {
        Page<User> page = userMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<User>()
                        .and(StrUtil.isNotBlank(keyword), w -> w
                                .like(User::getUsername, keyword)
                                .or().like(User::getNickname, keyword)
                                .or().like(User::getEmail, keyword))
                        .eq(role != null, User::getRole, role)
                        .eq(status != null, User::getStatus, status)
                        .orderByDesc(User::getCreateTime));
        List<UserVO> list = page.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        return new PageResult<>(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public void adminUpdateStatus(Long userId, Integer status) {
        User u = getById(userId);
        if (u == null) throw BizException.notFound("用户不存在");
        u.setStatus(status);
        userMapper.updateById(u);
    }

    @Override
    public void adminResetPassword(Long userId, String newPassword) {
        User u = getById(userId);
        if (u == null) throw BizException.notFound("用户不存在");
        u.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateById(u);
    }

    @Override
    public List<UserVO> listAll() {
        List<User> list = userMapper.selectList(new LambdaQueryWrapper<User>()
                .eq(User::getStatus, 1)
                .orderByDesc(User::getCreateTime));
        return list.stream().map(this::toVO).collect(Collectors.toList());
    }

    private UserVO toVO(User u) {
        if (u == null) return null;
        UserVO v = new UserVO();
        BeanUtil.copyProperties(u, v, "password");
        return v;
    }
}
