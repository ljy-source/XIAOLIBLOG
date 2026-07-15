package com.blog.modules.user.controller;

import com.blog.common.result.Result;
import com.blog.modules.user.service.UserService;
import com.blog.modules.user.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "用户公开资料")
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class PublicUserController {

    private final UserService userService;

    @Operation(summary = "公开用户资料")
    @GetMapping("/{id}")
    @PreAuthorize("permitAll()")
    public Result<UserVO> publicProfile(@PathVariable Long id) {
        return Result.success(userService.getProfile(id));
    }
}
