package com.blog.modules.article.controller;

import com.blog.common.result.Result;
import com.blog.modules.article.dto.TagDTO;
import com.blog.modules.article.service.TagService;
import com.blog.modules.article.vo.TagVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "标签管理")
@RestController
@RequestMapping("/api/v1/tags")
@RequiredArgsConstructor
public class TagController {

    private final TagService tagService;

    @Operation(summary = "标签列表 (公开)")
    @GetMapping
    public Result<List<TagVO>> list() {
        return Result.success(tagService.listAll());
    }

    @Operation(summary = "标签详情")
    @GetMapping("/{id}")
    public Result<TagVO> get(@PathVariable Long id) {
        return Result.success(tagService.getById(id));
    }

    @Operation(summary = "新建标签 (管理)")
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Long> create(@Valid @RequestBody TagDTO dto) {
        return Result.success(tagService.create(dto));
    }

    @Operation(summary = "更新标签 (管理)")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody TagDTO dto) {
        tagService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除标签 (管理)")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        tagService.delete(id);
        return Result.success();
    }
}
