package com.blog.modules.search.controller;

import com.blog.common.result.PageResult;
import com.blog.common.result.Result;
import com.blog.modules.article.vo.ArticleVO;
import com.blog.modules.search.dto.SearchQueryDTO;
import com.blog.modules.search.service.SearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "搜索")
@RestController
@RequestMapping("/api/v1/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    @Operation(summary = "全文搜索 + 多维筛选 (公开)")
    @GetMapping
    public Result<PageResult<ArticleVO>> search(SearchQueryDTO q) {
        return Result.success(searchService.search(q));
    }

    @Operation(summary = "搜索建议")
    @GetMapping("/suggest")
    public Result<List<String>> suggest(@RequestParam("keyword") String keyword,
                                        @RequestParam(defaultValue = "10") int limit) {
        return Result.success(searchService.suggest(keyword, limit));
    }
}
