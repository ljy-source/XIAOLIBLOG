package com.blog.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.common.constant.CommonConstants;
import com.blog.modules.user.entity.User;
import com.blog.modules.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 启动初始化: 创建默认账号
 *
 * <p>dev profile：创建弱口令测试账号 admin/user (密码 123456)，仅用于本地开发演示。</p>
 * <p>非 dev profile：仅当环境变量 BLOG_INIT_ADMIN_USERNAME / BLOG_INIT_ADMIN_PASSWORD 同时非空，
 * 且库中尚不存在任何 ADMIN 角色用户时，创建一个初始管理员。创建后建议立即在后台改密。
 * 这样既避免生产环境带弱口令账号，又解决了首次部署无管理员可登录的问题。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    @Value("${blog.init.admin.username:}")
    private String initAdminUsername;

    @Value("${blog.init.admin.password:}")
    private String initAdminPassword;

    @Value("${blog.init.admin.email:}")
    private String initAdminEmail;

    @Override
    public void run(String... args) {
        boolean isDev = environment.acceptsProfiles(org.springframework.core.env.Profiles.of("dev"));
        if (isDev) {
            // 本地开发：创建固定弱口令账号便于调试
            ensureUser("admin", "123456", "超级管理员", "admin@blog.com", CommonConstants.Role.ADMIN);
            ensureUser("user", "123456", "测试用户", "user@blog.com", CommonConstants.Role.USER);
            return;
        }

        // 生产环境：仅当显式配置了初始管理员凭据，且库中尚无任何管理员时创建
        if (initAdminUsername == null || initAdminUsername.isBlank()
                || initAdminPassword == null || initAdminPassword.isBlank()) {
            log.info("未配置 BLOG_INIT_ADMIN_USERNAME/PASSWORD，跳过初始管理员创建。"
                    + "如需创建管理员请配置后重启，或手动执行 SQL。");
            return;
        }

        Long adminCount = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getRole, CommonConstants.Role.ADMIN));
        if (adminCount != null && adminCount > 0) {
            log.debug("已存在管理员账号({}个)，跳过初始管理员创建", adminCount);
            return;
        }

        String email = (initAdminEmail == null || initAdminEmail.isBlank()) ? null : initAdminEmail;
        ensureUser(initAdminUsername, initAdminPassword, "管理员", email, CommonConstants.Role.ADMIN);
        log.warn("已创建初始管理员账号 [{}]。强烈建议立即登录后台修改密码！", initAdminUsername);
    }

    private void ensureUser(String username, String rawPwd, String nickname, String email, int role) {
        long n = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (n > 0) {
            log.debug("用户已存在, 跳过创建: {}", username);
            return;
        }
        User u = new User();
        u.setUsername(username);
        u.setPassword(passwordEncoder.encode(rawPwd));
        u.setNickname(nickname);
        u.setEmail(email);
        u.setRole(role);
        u.setStatus(CommonConstants.UserStatus.ENABLED);
        u.setAvatar("");
        userMapper.insert(u);
    }
}
