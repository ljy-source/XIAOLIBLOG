package com.blog.modules.article.service;

import com.blog.modules.article.dto.CategoryDTO;
import com.blog.modules.article.entity.Category;
import com.blog.modules.article.vo.CategoryVO;

import java.util.List;

public interface CategoryService {
    List<CategoryVO> listAll();
    CategoryVO getById(Long id);
    Long create(CategoryDTO dto);
    void update(Long id, CategoryDTO dto);
    void delete(Long id);
    void updateSort(Long id, Integer sort);
}
