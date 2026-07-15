package com.blog.modules.upload.controller;

import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 简单的本地文件访问 (供上传的图片预览)
 */
@Slf4j
@RestController
@RequestMapping("/api/files/view")
public class FileViewController {

    @Value("${blog.upload.base-dir}")
    private String baseDir;

    @GetMapping("/**")
    public void view(HttpServletResponse response, jakarta.servlet.http.HttpServletRequest request) throws IOException {
        String path = request.getRequestURI();
        String prefix = "/api/files/view/";
        if (!path.startsWith(prefix)) {
            response.setStatus(400);
            return;
        }
        String rel = path.substring(prefix.length());
        // 规范化基准目录与目标路径，杜绝 "../" 与同名前缀（如 /uploads-evil）穿越
        Path base = Paths.get(baseDir).toAbsolutePath().normalize();
        Path resolved = base.resolve(rel).normalize();
        if (!resolved.startsWith(base) || !Files.isRegularFile(resolved)) {
            response.setStatus(403);
            return;
        }
        File f = resolved.toFile();
        if (!f.exists() || !f.isFile()) {
            response.setStatus(404);
            return;
        }
        String mime = Files.probeContentType(f.toPath());
        if (mime != null) response.setContentType(mime);
        Files.copy(f.toPath(), response.getOutputStream());
    }
}
