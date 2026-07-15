package com.blog.modules.upload.service.impl;

import com.blog.common.exception.BizException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(MockitoExtension.class)
class UploadServiceImplTest {

    @InjectMocks
    private UploadServiceImpl service;

    @Test
    void uploadImage_rejectsDisallowedExtension() {
        MockMultipartFile file = new MockMultipartFile("file", "a.exe", "image/png", new byte[10]);
        assertThrows(BizException.class, () -> service.uploadImage(file, 1L));
    }

    @Test
    void uploadImage_rejectsEmptyFile() {
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", new byte[0]);
        assertThrows(BizException.class, () -> service.uploadImage(file, 1L));
    }

    @Test
    void uploadImage_rejectsMismatchedMagic() {
        ReflectionTestUtils.setField(service, "baseDir", System.getProperty("java.io.tmpdir"));
        ReflectionTestUtils.setField(service, "baseUrl", "/api/files/view/");
        // 文件名声称 png，但内容不是 PNG 魔数(89504E47...)，应被魔数校验拦截
        byte[] content = "NOTPNG!!".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", content);
        assertThrows(BizException.class, () -> service.uploadImage(file, 1L));
    }
}
