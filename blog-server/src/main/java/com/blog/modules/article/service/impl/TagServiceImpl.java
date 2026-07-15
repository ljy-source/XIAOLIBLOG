package com.blog.modules.article.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.common.exception.BizException;
import com.blog.modules.article.dto.TagDTO;
import com.blog.modules.article.entity.Article;
import com.blog.modules.article.entity.Tag;
import com.blog.modules.article.mapper.ArticleMapper;
import com.blog.modules.article.mapper.ArticleTagMapper;
import com.blog.modules.article.mapper.TagMapper;
import com.blog.modules.article.service.TagService;
import com.blog.modules.article.vo.TagVO;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TagServiceImpl implements TagService {

    private final TagMapper tagMapper;
    private final ArticleTagMapper articleTagMapper;
    private final ArticleMapper articleMapper;

    @Override
    @Cacheable(value = "tag:list", key = "'all'")
    public List<TagVO> listAll() {
        List<Tag> list = tagMapper.selectList(new LambdaQueryWrapper<Tag>()
                .orderByDesc(Tag::getArticleCount)
                .orderByAsc(Tag::getId));
        return list.stream().map(t -> {
            TagVO v = toVO(t);
            // 只统计已发布 (status=1) 文章的标签关联, 避免草稿/下架文章被计入, 也避免与分类口径不一致
            List<Long> aids = articleTagMapper.selectArticleIdsByTagId(t.getId());
            Long cnt = aids.isEmpty()
                    ? 0L
                    : articleMapper.selectCount(new LambdaQueryWrapper<Article>()
                            .in(Article::getId, aids)
                            .eq(Article::getStatus, 1));
            v.setArticleCount(cnt == null ? 0 : cnt.intValue());
            return v;
        }).collect(Collectors.toList());
    }

    @Override
    public TagVO getById(Long id) {
        Tag t = tagMapper.selectById(id);
        if (t == null) throw BizException.notFound("标签不存在");
        return toVO(t);
    }

    @Override
    @CacheEvict(value = "tag:list", allEntries = true)
    public Long create(TagDTO dto) {
        if (tagMapper.selectCount(new LambdaQueryWrapper<Tag>().eq(Tag::getName, dto.getName())) > 0) {
            throw BizException.badRequest("标签名已存在");
        }
        Tag t = new Tag();
        BeanUtil.copyProperties(dto, t);
        t.setArticleCount(0);
        tagMapper.insert(t);
        return t.getId();
    }

    @Override
    @CacheEvict(value = "tag:list", allEntries = true)
    public void update(Long id, TagDTO dto) {
        Tag t = tagMapper.selectById(id);
        if (t == null) throw BizException.notFound("标签不存在");
        if (StrUtil.isNotBlank(dto.getName()) && !dto.getName().equals(t.getName())) {
            if (tagMapper.selectCount(new LambdaQueryWrapper<Tag>().eq(Tag::getName, dto.getName()).ne(Tag::getId, id)) > 0) {
                throw BizException.badRequest("标签名已存在");
            }
            t.setName(dto.getName());
        }
        if (dto.getColor() != null) t.setColor(dto.getColor());
        if (dto.getDescription() != null) t.setDescription(dto.getDescription());
        tagMapper.updateById(t);
    }

    @Override
    @CacheEvict(value = "tag:list", allEntries = true)
    public void delete(Long id) {
        Tag t = tagMapper.selectById(id);
        if (t == null) throw BizException.notFound("标签不存在");
        if (t.getArticleCount() != null && t.getArticleCount() > 0) {
            throw BizException.badRequest("该标签下还有文章, 无法删除");
        }
        tagMapper.deleteById(id);
    }

    private TagVO toVO(Tag t) {
        if (t == null) return null;
        TagVO v = new TagVO();
        BeanUtil.copyProperties(t, v);
        return v;
    }
}
