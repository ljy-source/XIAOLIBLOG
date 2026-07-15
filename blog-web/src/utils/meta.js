/**
 * 轻量页面元信息（OG / Twitter Card）注入。
 * 由于本项目为 Vue SPA（非 SSR），社交爬虫抓取时若执行 JS 即可获得预览信息；
 * 同时在 index.html 写入静态默认值，保证无 JS 场景也有基础 OG 标签。
 */

const SITE_NAME = '小李日记'
const SITE_DESC = '一处安静的写作角落'

function upsertMeta(selector, attr, key, content) {
  let el = document.head.querySelector(selector)
  if (!el) {
    el = document.createElement('meta')
    el.setAttribute(attr, key)
    document.head.appendChild(el)
  }
  el.setAttribute('content', content || '')
}

export function setPageMeta({ title, description, image, url, type = 'article' } = {}) {
  const fullTitle = title ? `${title} · ${SITE_NAME}` : SITE_NAME
  document.title = fullTitle

  const desc = description || SITE_DESC
  // 基础 description
  upsertMeta('meta[name="description"]', 'name', 'description', desc)

  // Open Graph
  upsertMeta('meta[property="og:site_name"]', 'property', 'og:site_name', SITE_NAME)
  upsertMeta('meta[property="og:title"]', 'property', 'og:title', fullTitle)
  upsertMeta('meta[property="og:description"]', 'property', 'og:description', desc)
  upsertMeta('meta[property="og:type"]', 'property', 'og:type', type)
  if (url) upsertMeta('meta[property="og:url"]', 'property', 'og:url', url)
  if (image) upsertMeta('meta[property="og:image"]', 'property', 'og:image', image)

  // Twitter Card
  upsertMeta('meta[name="twitter:card"]', 'name', 'twitter:card', image ? 'summary_large_image' : 'summary')
  upsertMeta('meta[name="twitter:title"]', 'name', 'twitter:title', fullTitle)
  upsertMeta('meta[name="twitter:description"]', 'name', 'twitter:description', desc)
  if (image) upsertMeta('meta[name="twitter:image"]', 'name', 'twitter:image', image)
}

export function resetPageMeta() {
  setPageMeta({})
}
