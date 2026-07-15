package com.blog.modules.log.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.common.result.PageResult;
import com.blog.modules.log.entity.LoginLog;
import com.blog.modules.log.entity.OperationLog;
import com.blog.modules.log.mapper.LoginLogMapper;
import com.blog.modules.log.mapper.OperationLogMapper;
import com.blog.modules.log.service.LogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class LogServiceImpl implements LogService {

    private final LoginLogMapper loginLogMapper;
    private final OperationLogMapper operationLogMapper;

    @Override
    @Async
    public void recordLoginLog(String username, String ip, String message, int status, String errorMsg) {
        try {
            LoginLog log = new LoginLog();
            log.setUsername(username);
            log.setIp(ip);
            log.setStatus(status);
            log.setMessage(errorMsg != null ? errorMsg : message);
            log.setLoginTime(LocalDateTime.now());
            if (log.getMessage() != null && log.getMessage().length() > 250) {
                log.setMessage(log.getMessage().substring(0, 250));
            }
            loginLogMapper.insert(log);
        } catch (Exception e) {
            LogServiceImpl.log.warn("记录登录日志失败: {}", e.getMessage());
        }
    }

    @Override
    @Async
    public void recordOperationLog(OperationLog opLog) {
        try {
            if (opLog.getCreateTime() == null) {
                opLog.setCreateTime(LocalDateTime.now());
            }
            if (opLog.getParams() != null && opLog.getParams().length() > 4000) {
                opLog.setParams(opLog.getParams().substring(0, 4000));
            }
            operationLogMapper.insert(opLog);
        } catch (Exception e) {
            log.warn("记录操作日志失败: {}", e.getMessage());
        }
    }

    @Override
    public PageResult<LoginLog> pageLoginLog(long pageNum, long pageSize, String keyword) {
        Page<LoginLog> p = loginLogMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<LoginLog>()
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(LoginLog::getUsername, keyword).or().like(LoginLog::getIp, keyword))
                        .orderByDesc(LoginLog::getLoginTime));
        return new PageResult<>(p.getRecords(), p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Override
    public PageResult<OperationLog> pageOperationLog(long pageNum, long pageSize, String keyword, Long userId) {
        Page<OperationLog> p = operationLogMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<OperationLog>()
                        .and(StrUtil.isNotBlank(keyword), w -> w.like(OperationLog::getUsername, keyword).or().like(OperationLog::getModule, keyword))
                        .eq(userId != null, OperationLog::getUserId, userId)
                        .orderByDesc(OperationLog::getCreateTime));
        return new PageResult<>(p.getRecords(), p.getTotal(), p.getCurrent(), p.getSize());
    }

    public static String currentIp() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) return null;
            HttpServletRequest req = attrs.getRequest();
            String ip = req.getHeader("X-Forwarded-For");
            if (StrUtil.isBlank(ip) || "unknown".equalsIgnoreCase(ip)) {
                ip = req.getHeader("X-Real-IP");
            }
            if (StrUtil.isBlank(ip) || "unknown".equalsIgnoreCase(ip)) {
                ip = req.getRemoteAddr();
            }
            if (ip != null && ip.contains(",")) {
                ip = ip.split(",")[0].trim();
            }
            return ip;
        } catch (Exception e) {
            return null;
        }
    }
}
