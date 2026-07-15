package com.blog.modules.user.service.impl;

import com.blog.common.constant.CommonConstants;
import com.blog.common.exception.BizException;
import com.blog.common.ratelimit.RateLimit;
import com.blog.modules.user.service.EmailCodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;

/**
 * 邮箱验证码服务实现
 * 使用Redis存储验证码，有效期5分钟
 * 通过SMTP发送验证码邮件
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailCodeServiceImpl implements EmailCodeService {

    private final StringRedisTemplate redisTemplate;
    private final JavaMailSender mailSender;

    @Value("${blog.mail.from:noreply@example.com}")
    private String mailFrom;

    @Value("${blog.mail.site-name:小李日记}")
    private String siteName;

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int CODE_LENGTH = 6;
    private static final Duration CODE_EXPIRE = Duration.ofMinutes(5);
    private static final Duration COOLDOWN = Duration.ofSeconds(60);
    private static final int MAX_VERIFY_FAIL = 5;
    private static final Duration FAIL_LOCK = Duration.ofMinutes(15);

    @Override
    @RateLimit(name = "email-code", by = "ip", limit = 10, window = 60,
            message = "发送频率过高，请稍后再试")
    public void sendCode(String email, String type, String ip) {
        String code = generateCode();
        String key = buildKey(email, type);
        String cooldownKey = buildCooldownKey(email, type);

        // 检查冷却时间
        if (Boolean.TRUE.equals(redisTemplate.hasKey(cooldownKey))) {
            log.warn("验证码发送过于频繁: email={}, type={}", email, type);
            throw BizException.rateLimit("验证码发送过于频繁，请稍后再试");
        }

        // 存储验证码
        redisTemplate.opsForValue().set(key, code, CODE_EXPIRE);

        // 设置冷却时间
        redisTemplate.opsForValue().set(cooldownKey, "1", COOLDOWN);

        // 发送邮件
        try {
            sendEmail(email, type, code);
            log.info("验证码邮件已发送: email={}, type={}", email, type);
        } catch (Exception e) {
            log.error("验证码邮件发送失败: email={}, type={}, error={}", email, type, e.getMessage());
            // 发送失败时删除验证码，让用户可以重新发送
            redisTemplate.delete(key);
            redisTemplate.delete(cooldownKey);
            throw new RuntimeException("邮件发送失败，请稍后再试");
        }
    }

    /**
     * 发送验证码邮件
     */
    private void sendEmail(String to, String type, String code) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(to);
        
        String action = actionText(type);
        message.setSubject("【" + siteName + "】" + action + "验证码");
        message.setText(buildEmailContent(code, type));
        
        mailSender.send(message);
    }

    /**
     * 验证码用途对应的中文动作文案
     */
    private String actionText(String type) {
        if ("login".equals(type)) {
            return "登录";
        }
        if ("update-email".equals(type)) {
            return "修改邮箱";
        }
        return "注册";
    }

    /**
     * 构建邮件内容
     */
    private String buildEmailContent(String code, String type) {
        String action = actionText(type);
        StringBuilder sb = new StringBuilder();
        sb.append("您正在").append(action).append(siteName).append("账号\n\n");
        sb.append("验证码：").append(code).append("\n\n");
        sb.append("验证码有效期为5分钟，请尽快使用。\n");
        sb.append("如非本人操作，请忽略此邮件。\n\n");
        sb.append("---\n");
        sb.append(siteName);
        return sb.toString();
    }

    @Override
    public boolean verifyCode(String email, String type, String code) {
        if (email == null || type == null || code == null) {
            return false;
        }

        // 失败次数过多则临时锁定，阻止对 6 位纯数字验证码的暴力枚举
        String failKey = buildFailKey(email, type);
        String failStr = redisTemplate.opsForValue().get(failKey);
        int fails = (failStr == null) ? 0 : Integer.parseInt(failStr);
        if (fails >= MAX_VERIFY_FAIL) {
            log.warn("验证码尝试次数过多已临时锁定: email={}, type={}", email, type);
            return false;
        }

        String key = buildKey(email, type);
        String storedCode = redisTemplate.opsForValue().get(key);

        if (storedCode == null) {
            log.debug("验证码已过期或不存在: email={}, type={}", email, type);
            return false;
        }

        boolean valid = storedCode.equals(code);
        if (!valid) {
            log.warn("验证码错误: email={}, type={}", email, type);
            // 累计失败次数，达到上限后临时锁定一段时间
            redisTemplate.opsForValue().increment(failKey);
            redisTemplate.expire(failKey, FAIL_LOCK);
        } else {
            // 验证成功：一次性消费验证码并清除失败计数
            redisTemplate.delete(failKey);
            redisTemplate.delete(key);
        }
        return valid;
    }

    @Override
    public void deleteCode(String email, String type) {
        String key = buildKey(email, type);
        redisTemplate.delete(key);
    }

    private String buildKey(String email, String type) {
        // 格式：blog:email:code:{type}:{email}
        return CommonConstants.CacheKey.PREFIX + "email:code:" + type + ":" + email;
    }

    private String buildCooldownKey(String email, String type) {
        // 格式：blog:email:cooldown:{type}:{email}
        return CommonConstants.CacheKey.PREFIX + "email:cooldown:" + type + ":" + email;
    }

    private String buildFailKey(String email, String type) {
        // 格式：blog:email:fail:{type}:{email}
        return CommonConstants.CacheKey.PREFIX + "email:fail:" + type + ":" + email;
    }

    private String generateCode() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(RANDOM.nextInt(10));
        }
        return sb.toString();
    }
}