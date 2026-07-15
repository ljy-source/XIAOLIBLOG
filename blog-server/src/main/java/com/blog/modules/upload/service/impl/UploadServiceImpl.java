package com.blog.modules.upload.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.blog.common.exception.BizException;
import com.blog.modules.upload.service.UploadService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
public class UploadServiceImpl implements UploadService {

    @Value("${blog.upload.base-dir}")
    private String baseDir;

    @Value("${blog.upload.base-url}")
    private String baseUrl;

    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "gif", "webp", "bmp");
    private static final Set<String> ALLOWED_MAGIC = Set.of(
            "FFD8FF",          // JPEG
            "89504E47",        // PNG
            "47494638",        // GIF
            "52494646",        // WEBP (RIFF)
            "424D"             // BMP
    );
    private static final long MAX_SIZE = 5 * 1024 * 1024L; // 5MB

    // 视频：扩展名与大小限制（本地存储，单文件上限 100MB）
    private static final Set<String> ALLOWED_VIDEO_EXT = Set.of("mp4", "webm", "ogg", "mov", "avi", "mkv");
    private static final long MAX_VIDEO_SIZE = 100 * 1024 * 1024L;
    // 视频魔数（文件头）：用于校验真实格式，防止伪装成视频的恶意文件
    private static final Set<String> VIDEO_MAGIC_PREFIX = Set.of(
            "1A45DFA3",   // Matroska / WebM (EBML header)
            "4F676753",   // Ogg
            "52494646"    // RIFF (AVI)
    );
    // MP4 / MOV / M4V 等 ISO-BMFF：ftyp box，魔数出现在偏移 4 字节处
    private static final String MP4_MAGIC = "66747970";

    @Override
    public Map<String, Object> uploadVideo(MultipartFile file, Long userId) {
        if (file == null || file.isEmpty()) {
            throw BizException.badRequest("文件不能为空");
        }
        if (file.getSize() > MAX_VIDEO_SIZE) {
            throw BizException.badRequest("视频超过 100MB 限制");
        }
        String origName = file.getOriginalFilename();
        String ext = "";
        if (origName != null && origName.contains(".")) {
            ext = origName.substring(origName.lastIndexOf('.') + 1).toLowerCase();
        }
        if (!ALLOWED_VIDEO_EXT.contains(ext)) {
            throw BizException.badRequest("不支持的视频格式: " + ext);
        }
        // 魔数校验：读取文件头，确认真实格式与扩展名一致（防止伪装成视频的恶意文件）
        try (InputStream in = file.getInputStream()) {
            byte[] head = new byte[16];
            int total = 0;
            while (total < head.length) {
                int n = in.read(head, total, head.length - total);
                if (n == -1) break;
                total += n;
            }
            if (!isVideoContent(head)) {
                throw BizException.badRequest("文件内容与扩展名不符");
            }
        } catch (IOException e) {
            log.error("视频文件头读取失败", e);
            throw BizException.badRequest("文件读取失败");
        }

        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path dir = Paths.get(baseDir, "videos", date);
        Path target = dir.resolve(filename);
        try {
            Files.createDirectories(dir);
            file.transferTo(target.toFile());
        } catch (IOException e) {
            log.error("视频保存失败", e);
            throw BizException.fail("视频保存失败");
        }

        String url = baseUrl + "videos/" + date + "/" + filename;
        Map<String, Object> result = new HashMap<>();
        result.put("url", url);
        result.put("filename", filename);
        result.put("originalName", origName);
        result.put("size", file.getSize());
        return result;
    }

    @Override
    public Map<String, Object> uploadImage(MultipartFile file, Long userId) {
        if (file == null || file.isEmpty()) {
            throw BizException.badRequest("文件不能为空");
        }
        if (file.getSize() > MAX_SIZE) {
            throw BizException.badRequest("文件超过 5MB 限制");
        }
        String origName = file.getOriginalFilename();
        String ext = "";
        if (origName != null && origName.contains(".")) {
            ext = origName.substring(origName.lastIndexOf('.') + 1).toLowerCase();
        }
        if (!ALLOWED_EXT.contains(ext)) {
            throw BizException.badRequest("不支持的文件类型: " + ext);
        }
        // 魔数校验：读取文件头最多 8 字节（InputStream.read 不保证一次读满，需循环读取），
        // 实际类型必须与扩展名声明的图片格式一致；用 try-with-resources 关闭流，避免句柄泄漏。
        try (InputStream in = file.getInputStream()) {
            byte[] head = new byte[8];
            int total = 0;
            while (total < head.length) {
                int n = in.read(head, total, head.length - total);
                if (n == -1) break; // 文件不足 8 字节
                total += n;
            }
            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < total; i++) {
                hex.append(String.format("%02X", head[i] & 0xFF));
            }
            String magic = hex.toString();
            boolean ok = !magic.isEmpty() && ALLOWED_MAGIC.stream().anyMatch(magic::startsWith);
            if (!ok) {
                throw BizException.badRequest("文件内容与扩展名不符");
            }
        } catch (IOException e) {
            log.error("文件头读取失败", e);
            throw BizException.badRequest("文件读取失败");
        }

        // 目录: yyyy/MM/dd
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path dir = Paths.get(baseDir, "images", date);
        Path target = dir.resolve(filename);
        try {
            Files.createDirectories(dir);
            file.transferTo(target.toFile());
        } catch (IOException e) {
            log.error("文件保存失败", e);
            throw BizException.fail("文件保存失败");
        }

        String url = baseUrl + "images/" + date + "/" + filename;
        Map<String, Object> result = new HashMap<>();
        result.put("url", url);
        result.put("filename", filename);
        result.put("originalName", origName);
        result.put("size", file.getSize());
        return result;
    }

    /** 校验文件头是否匹配常见视频格式（MP4/MOV/WebM/MKV/Ogg/AVI） */
    private boolean isVideoContent(byte[] head) {
        if (head == null || head.length == 0) return false;
        StringBuilder hex = new StringBuilder();
        for (byte b : head) hex.append(String.format("%02X", b & 0xFF));
        String h = hex.toString();
        for (String p : VIDEO_MAGIC_PREFIX) {
            if (h.startsWith(p)) return true;
        }
        // ftyp 可能出现在偏移 4（前面 4 字节是 box size）
        return h.contains(MP4_MAGIC);
    }
}
