package com.blog.modules.upload.controller;

import com.blog.common.result.Result;
import com.blog.modules.upload.service.UploadService;
import com.blog.security.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@Tag(name = "文件上传")
@RestController
@RequestMapping("/api/v1/upload")
@RequiredArgsConstructor
public class UploadController {

    private final UploadService uploadService;

    @Operation(summary = "上传图片")
    @PostMapping("/image")
    @PreAuthorize("isAuthenticated()")
    public Result<Map<String, Object>> image(@RequestParam("file") MultipartFile file) {
        return Result.success(uploadService.uploadImage(file, SecurityUtil.getCurrentUserId()));
    }

    @Operation(summary = "上传视频")
    @PostMapping("/video")
    @PreAuthorize("isAuthenticated()")
    public Result<Map<String, Object>> video(@RequestParam("file") MultipartFile file) {
        return Result.success(uploadService.uploadVideo(file, SecurityUtil.getCurrentUserId()));
    }
}
