package com.blog.common.util;

import com.blog.common.exception.BizException;

import java.util.regex.Pattern;

/**
 * 密码复杂度校验工具
 * 规则：8-32位，至少包含3类字符（小写、大写、数字、特殊符号）
 * 特殊符号：!@#$%^&*()_+-=[]{}|;:,.?~
 */
public class PasswordValidator {

    private static final Pattern LOWER = Pattern.compile("[a-z]");
    private static final Pattern UPPER = Pattern.compile("[A-Z]");
    private static final Pattern DIGIT = Pattern.compile("[0-9]");
    private static final Pattern SPECIAL = Pattern.compile("[!@#$%^&*()_+\\-=\\[\\]{}|;:,.?~]");

    private static final int MIN_LENGTH = 8;
    private static final int MAX_LENGTH = 32;

    /**
     * 校验密码复杂度，不通过则抛出 BizException
     *
     * @param password 密码（明文）
     * @throws BizException 密码不符合要求时抛出
     */
    public static void validate(String password) {
        if (password == null || password.isEmpty()) {
            throw BizException.badRequest("密码不能为空");
        }

        int len = password.length();
        if (len < MIN_LENGTH) {
            throw BizException.badRequest("密码长度至少" + MIN_LENGTH + "位");
        }
        if (len > MAX_LENGTH) {
            throw BizException.badRequest("密码长度不能超过" + MAX_LENGTH + "位");
        }

        int categoryCount = 0;
        if (LOWER.matcher(password).find()) categoryCount++;
        if (UPPER.matcher(password).find()) categoryCount++;
        if (DIGIT.matcher(password).find()) categoryCount++;
        if (SPECIAL.matcher(password).find()) categoryCount++;

        if (categoryCount < 3) {
            throw BizException.badRequest("密码需包含至少3类字符：小写字母、大写字母、数字、特殊符号");
        }
    }

    /**
     * 校验密码复杂度，返回是否有效
     *
     * @param password 密码（明文）
     * @return 是否符合复杂度要求
     */
    public static boolean isValid(String password) {
        try {
            validate(password);
            return true;
        } catch (BizException e) {
            return false;
        }
    }
}