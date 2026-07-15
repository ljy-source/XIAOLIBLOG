package com.blog.modules.article.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.common.exception.BizException;
import com.blog.modules.article.dto.CategoryDTO;
import com.blog.modules.article.entity.Article;
import com.blog.modules.article.entity.Category;
import com.blog.modules.article.mapper.ArticleMapper;
import com.blog.modules.article.mapper.CategoryMapper;
import com.blog.modules.article.service.CategoryService;
import com.blog.modules.article.vo.CategoryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryMapper categoryMapper;
    private final ArticleMapper articleMapper;

    @Override
    @Cacheable(value = "category:list", key = "'all'")
    public List<CategoryVO> listAll() {
        List<Category> list = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .orderByAsc(Category::getSort)
                .orderByAsc(Category::getId));
        return list.stream().map(c -> {
            CategoryVO v = toVO(c);
            // 实时统计已发布文章数, 不依赖冗余字段 article_count
            Long cnt = articleMapper.selectCount(new LambdaQueryWrapper<Article>()
                    .eq(Article::getCategoryId, c.getId())
                    .eq(Article::getStatus, 1));
            v.setArticleCount(cnt == null ? 0 : cnt.intValue());
            return v;
        }).collect(Collectors.toList());
    }

    @Override
    public CategoryVO getById(Long id) {
        Category c = categoryMapper.selectById(id);
        if (c == null) throw BizException.notFound("分类不存在");
        return toVO(c);
    }

    @Override
    @CacheEvict(value = "category:list", allEntries = true)
    public Long create(CategoryDTO dto) {
        if (categoryMapper.selectCount(new LambdaQueryWrapper<Category>().eq(Category::getName, dto.getName())) > 0) {
            throw BizException.badRequest("分类名已存在");
        }
        Category c = new Category();
        BeanUtil.copyProperties(dto, c);
        if (c.getParentId() == null) c.setParentId(0L);
        if (c.getSort() == null) c.setSort(0);
        c.setArticleCount(0);
        categoryMapper.insert(c);
        return c.getId();
    }

    @Override
    @CacheEvict(value = "category:list", allEntries = true)
    public void update(Long id, CategoryDTO dto) {
        Category c = categoryMapper.selectById(id);
        if (c == null) throw BizException.notFound("分类不存在");
        if (StrUtil.isNotBlank(dto.getName()) && !dto.getName().equals(c.getName())) {
            if (categoryMapper.selectCount(new LambdaQueryWrapper<Category>().eq(Category::getName, dto.getName()).ne(Category::getId, id)) > 0) {
                throw BizException.badRequest("分类名已存在");
            }
            c.setName(dto.getName());
        }
        if (dto.getDescription() != null) c.setDescription(dto.getDescription());
        if (dto.getCoverImage() != null) c.setCoverImage(dto.getCoverImage());
        if (dto.getParentId() != null) c.setParentId(dto.getParentId());
        if (dto.getSort() != null) c.setSort(dto.getSort());
        categoryMapper.updateById(c);
    }

    @Override
    @CacheEvict(value = "category:list", allEntries = true)
    public void delete(Long id) {
        Category c = categoryMapper.selectById(id);
        if (c == null) throw BizException.notFound("分类不存在");
        if (c.getArticleCount() != null && c.getArticleCount() > 0) {
            throw BizException.badRequest("该分类下还有文章, 无法删除");
        }
        categoryMapper.deleteById(id);
    }

    @Override
    @CacheEvict(value = "category:list", allEntries = true)
    public void updateSort(Long id, Integer sort) {
        Category c = categoryMapper.selectById(id);
        if (c == null) throw BizException.notFound("分类不存在");
        c.setSort(sort);
        categoryMapper.updateById(c);
    }

    private CategoryVO toVO(Category c) {
        if (c == null) return null;
        CategoryVO v = new CategoryVO();
        BeanUtil.copyProperties(c, v);
        return v;
    }
}
