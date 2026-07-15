package com.blog.modules.site.service;

import com.blog.modules.site.entity.FriendLink;
import com.blog.modules.site.entity.SiteConfig;

import java.util.List;
import java.util.Map;

public interface SiteService {
    List<FriendLink> listFriendLinks();
    Long saveFriendLink(FriendLink link);
    void updateFriendLink(Long id, FriendLink link);
    void deleteFriendLink(Long id);

    Map<String, String> getConfigMap();
    void saveConfig(String key, String value, String description);
    void deleteConfig(String key);

    /** 批量保存配置项（key-value map），用于站点设置页面一次性提交 */
    void saveBatchConfig(Map<String, String> config);
}
