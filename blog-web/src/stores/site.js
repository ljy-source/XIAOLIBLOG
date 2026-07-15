import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getCategories } from '@/api/category'
import { getTags } from '@/api/tag'
import { getFriendLinks, getSiteConfig } from '@/api/site'

export const useSiteStore = defineStore('site', () => {
  const categories = ref([])
  const tags = ref([])
  const friendLinks = ref([])
  const siteConfig = ref({})
  const loaded = ref(false)

  async function fetchAll() {
    await Promise.all([fetchCategories(), fetchTags(), fetchSiteConfig()])
    loaded.value = true
  }

  async function fetchCategories() {
    try {
      const data = await getCategories()
      let list = Array.isArray(data) ? data : []
      // 保证「其他」分类始终出现在分类相关页面（与发帖下拉一致）：
      // 若接口返回里还没有（多因 Redis 分类缓存未刷新），则前端兜底补上。
      // 按名称去重，缓存刷新后接口返回真实「其他」也不会重复。
      if (!list.some((c) => c.name === '其他')) {
        list = [
          ...list,
          { id: 5, name: '其他', description: '未分类/其他', articleCount: 0 }
        ]
      }
      categories.value = list
    } catch (e) {
      categories.value = []
    }
  }

  async function fetchTags() {
    try {
      const data = await getTags()
      tags.value = Array.isArray(data) ? data : []
    } catch (e) {
      tags.value = []
    }
  }

  async function fetchSiteConfig() {
    try {
      const [config, links] = await Promise.all([getSiteConfig(), getFriendLinks()])
      siteConfig.value = config || {}
      friendLinks.value = Array.isArray(links) ? links : []
    } catch (e) {
      siteConfig.value = {}
      friendLinks.value = []
    }
  }

  function getConfig(key, fallback = '') {
    const v = siteConfig.value?.[key]
    return v === undefined || v === null ? fallback : v
  }

  return {
    categories,
    tags,
    friendLinks,
    siteConfig,
    loaded,
    fetchAll,
    fetchCategories,
    fetchTags,
    fetchSiteConfig,
    getConfig
  }
})
