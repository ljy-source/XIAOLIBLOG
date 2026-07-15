package com.blog.modules.site.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.common.exception.BizException;
import com.blog.modules.site.entity.FriendLink;
import com.blog.modules.site.entity.SiteConfig;
import com.blog.modules.site.mapper.FriendLinkMapper;
import com.blog.modules.site.mapper.SiteConfigMapper;
import com.blog.modules.site.service.SiteService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SiteServiceImpl implements SiteService {

    private final FriendLinkMapper friendLinkMapper;
    private final SiteConfigMapper siteConfigMapper;

    @Override
    @Cacheable(value = "site:friend", key = "'all'")
    public List<FriendLink> listFriendLinks() {
        return friendLinkMapper.selectList(new LambdaQueryWrapper<FriendLink>()
                .eq(FriendLink::getStatus, 1)
                .orderByAsc(FriendLink::getSort));
    }

    @Override
    @CacheEvict(value = "site:friend", allEntries = true)
    public Long saveFriendLink(FriendLink link) {
        link.setId(null);
        if (link.getStatus() == null) link.setStatus(1);
        if (link.getSort() == null) link.setSort(0);
        friendLinkMapper.insert(link);
        return link.getId();
    }

    @Override
    @CacheEvict(value = "site:friend", allEntries = true)
    public void updateFriendLink(Long id, FriendLink link) {
        FriendLink exist = friendLinkMapper.selectById(id);
        if (exist == null) throw BizException.notFound("友链不存在");
        if (link.getName() != null) exist.setName(link.getName());
        if (link.getUrl() != null) exist.setUrl(link.getUrl());
        if (link.getAvatar() != null) exist.setAvatar(link.getAvatar());
        if (link.getDescription() != null) exist.setDescription(link.getDescription());
        if (link.getSort() != null) exist.setSort(link.getSort());
        if (link.getStatus() != null) exist.setStatus(link.getStatus());
        friendLinkMapper.updateById(exist);
    }

    @Override
    @CacheEvict(value = "site:friend", allEntries = true)
    public void deleteFriendLink(Long id) {
        friendLinkMapper.deleteById(id);
    }

    @Override
    @Cacheable(value = "site:config", key = "'map'")
    public Map<String, String> getConfigMap() {
        return siteConfigMapper.selectList(null).stream()
                .collect(Collectors.toMap(SiteConfig::getConfigKey, SiteConfig::getConfigValue, (a, b) -> b));
    }

    @Override
    @CacheEvict(value = "site:config", allEntries = true)
    public void saveConfig(String key, String value, String description) {
        SiteConfig c = siteConfigMapper.selectOne(new LambdaQueryWrapper<SiteConfig>()
                .eq(SiteConfig::getConfigKey, key));
        if (c == null) {
            c = new SiteConfig();
            c.setConfigKey(key);
            c.setConfigValue(value);
            c.setDescription(description);
            siteConfigMapper.insert(c);
        } else {
            c.setConfigValue(value);
            if (description != null) c.setDescription(description);
            siteConfigMapper.updateById(c);
        }
    }

    @Override
    @CacheEvict(value = "site:config", allEntries = true)
    public void deleteConfig(String key) {
        siteConfigMapper.delete(new LambdaQueryWrapper<SiteConfig>().eq(SiteConfig::getConfigKey, key));
    }

    @Override
    @CacheEvict(value = "site:config", allEntries = true)
    public void saveBatchConfig(Map<String, String> config) {
        if (config == null || config.isEmpty()) return;
        for (Map.Entry<String, String> entry : config.entrySet()) {
            saveConfig(entry.getKey(), entry.getValue(), null);
        }
    }
}
