package com.blog.modules.log.service;

import com.blog.common.result.PageResult;
import com.blog.modules.log.entity.LoginLog;
import com.blog.modules.log.entity.OperationLog;

public interface LogService {

    void recordLoginLog(String username, String ip, String message, int status, String errorMsg);

    void recordOperationLog(OperationLog log);

    PageResult<LoginLog> pageLoginLog(long pageNum, long pageSize, String keyword);

    PageResult<OperationLog> pageOperationLog(long pageNum, long pageSize, String keyword, Long userId);
}
