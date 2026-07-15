package com.blog.modules.search.service;

import com.blog.common.result.PageResult;
import com.blog.modules.article.vo.ArticleVO;
import com.blog.modules.search.dto.SearchQueryDTO;

import java.util.List;

public interface SearchService {
    PageResult<ArticleVO> search(SearchQueryDTO q);
    List<String> suggest(String keyword, int limit);
}
