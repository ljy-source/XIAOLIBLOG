package com.blog.modules.user.service;

/**
 * 邮箱验证码服务
 */
public interface EmailCodeService {

    /**
     * 发送验证码
     *
     * @param email 邮箱地址
     * @param type  类型：login / register / update-email
     * @param ip    调用方 IP，用于限流防止邮件炸弹
     */
    void sendCode(String email, String type, String ip);

    /**
     * 校验验证码
     *
     * @param email 邮箱地址
     * @param type  类型：login / register
     * @param code  用户输入的验证码
     * @return 是否正确
     */
    boolean verifyCode(String email, String type, String code);

    /**
     * 删除验证码（验证成功后调用）
     *
     * @param email 邮箱地址
     * @param type  类型
     */
    void deleteCode(String email, String type);
}