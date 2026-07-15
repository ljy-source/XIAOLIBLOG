package com.blog.modules.article.service;

import com.blog.modules.article.dto.TagDTO;
import com.blog.modules.article.vo.TagVO;

import java.util.List;

public interface TagService {
    List<TagVO> listAll();
    TagVO getById(Long id);
    Long create(TagDTO dto);
    void update(Long id, TagDTO dto);
    void delete(Long id);
}
