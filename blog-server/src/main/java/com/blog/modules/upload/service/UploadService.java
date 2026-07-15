package com.blog.modules.upload.service;

import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

public interface UploadService {
    /** 上传单个文件 (图片) */
    Map<String, Object> uploadImage(MultipartFile file, Long userId);

    /** 上传视频文件，返回可访问 URL（与图片共用 base-dir / base-url） */
    Map<String, Object> uploadVideo(MultipartFile file, Long userId);
}
