<template>
  <footer class="app-footer">
    <!-- 装饰波纹 -->
    <div class="footer-decor">
      <svg viewBox="0 0 1200 80" preserveAspectRatio="none" class="decor-svg">
        <path
          d="M0,40 C200,80 400,0 600,40 C800,80 1000,0 1200,40 L1200,80 L0,80 Z"
          fill="var(--color-bg-alt)"
          opacity="0.5"
        />
      </svg>
    </div>

    <div class="container footer-inner">
      <div class="footer-grid">
        <div class="footer-brand">
          <div class="brand-row">
            <div class="brand-text">
              <div class="brand-name">小李日记</div>
              <div class="brand-en">XIAO LI'S DIARY</div>
            </div>
          </div>
          <p class="brand-desc">{{ aboutDesc }}</p>
          <div class="brand-stats">
            <div class="stat-item">
              <span class="stat-num">{{ stats.articleCount || 0 }}</span>
              <span class="stat-label">文章</span>
            </div>
            <span class="stat-sep">·</span>
            <div class="stat-item">
              <span class="stat-num">{{ stats.tagCount || 0 }}</span>
              <span class="stat-label">标签</span>
            </div>
            <span class="stat-sep">·</span>
            <div class="stat-item">
              <span class="stat-num">{{ stats.categoryCount || 0 }}</span>
              <span class="stat-label">分类</span>
            </div>
            <span class="stat-sep">·</span>
            <div class="stat-item highlight">
              <span class="stat-num">{{ formatNumber(stats.totalViews) || 0 }}</span>
              <span class="stat-label">访问</span>
            </div>
          </div>
        </div>

        <div class="footer-col">
          <h4 class="col-title">
            <span class="title-bar"></span>
            快速导航
          </h4>
          <ul class="col-list">
            <li>
              <router-link to="/">
                <span class="link-dot"></span>
                <span class="link-text">首页</span>
              </router-link>
            </li>
            <li>
              <router-link to="/archive">
                <span class="link-dot"></span>
                <span class="link-text">归档</span>
              </router-link>
            </li>
            <li>
              <router-link to="/category/all">
                <span class="link-dot"></span>
                <span class="link-text">分类</span>
              </router-link>
            </li>
            <li>
              <router-link to="/tag/all">
                <span class="link-dot"></span>
                <span class="link-text">标签</span>
              </router-link>
            </li>
            <li>
              <router-link to="/about">
                <span class="link-dot"></span>
                <span class="link-text">关于</span>
              </router-link>
            </li>
            <li>
              <router-link to="/sitemap">
                <span class="link-dot"></span>
                <span class="link-text">站点地图</span>
              </router-link>
            </li>
          </ul>
        </div>

        <div class="footer-col">
          <h4 class="col-title">
            <span class="title-bar"></span>
            友情链接
          </h4>
          <ul class="col-list friend-list">
            <li v-for="link in friendLinks" :key="link.id">
              <a :href="link.url" target="_blank" rel="noopener">
                <span class="link-dot"></span>
                <span class="link-text">{{ link.name }}</span>
                <el-icon class="link-ext"><Share /></el-icon>
              </a>
            </li>
            <li v-if="!friendLinks.length" class="empty-tip">
              <span class="link-dot empty"></span>
              暂无友链
            </li>
          </ul>
        </div>

        <div class="footer-col">
          <h4 class="col-title">
            <span class="title-bar"></span>
            联系
          </h4>
          <ul class="col-list">
            <li v-if="email">
              <a :href="`mailto:${email}`">
                <el-icon><Message /></el-icon>
                <span class="link-text">{{ email }}</span>
              </a>
            </li>
            <li v-if="icp">
              <a :href="icpLink" target="_blank" rel="noopener">
                <el-icon><Postcard /></el-icon>
                <span class="link-text">{{ icp }}</span>
              </a>
            </li>
            <li v-if="github">
              <a :href="github" target="_blank" rel="noopener">
                <el-icon><Link /></el-icon>
                <span class="link-text">GitHub</span>
                <el-icon class="link-ext"><Share /></el-icon>
              </a>
            </li>
            <li class="empty-tip" v-if="!email && !icp && !github">
              <span class="link-dot empty"></span>
              暂未配置
            </li>
          </ul>
        </div>
      </div>

      <div class="footer-bottom">
        <div class="bottom-left">
          <span class="copyright">© {{ year }} {{ siteName }} · 记录思考，沉淀生活</span>
        </div>
        <div class="bottom-center">
          <span class="motto">「 静 水 流 深 」</span>
        </div>
        <div class="bottom-right">
          <span class="icp-tag">Made with <span class="heart">❤</span> by 小李</span>
        </div>
      </div>
    </div>
  </footer>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useSiteStore } from '@/stores/site'
import { getOverview } from '@/api/article'
import { formatNumber } from '@/utils/format'
import { Message, Postcard, Link, Share } from '@element-plus/icons-vue'

const siteStore = useSiteStore()
const stats = ref({})

const siteName = computed(() => siteStore.getConfig('siteName', '小李日记'))
const aboutDesc = computed(() => siteStore.getConfig('siteDesc', '一个温暖的小角落，分享技术与生活的思考。'))
const email = computed(() => siteStore.getConfig('email', ''))
const icp = computed(() => siteStore.getConfig('icp', ''))
const github = computed(() => siteStore.getConfig('github', ''))
const friendLinks = computed(() => siteStore.friendLinks)
const icpLink = computed(() => {
  const url = siteStore.getConfig('icpLink', 'https://beian.miit.gov.cn')
  return url || 'https://beian.miit.gov.cn'
})
const year = new Date().getFullYear()

onMounted(async () => {
  try {
    const data = await getOverview()
    stats.value = data || {}
  } catch (e) {
    stats.value = {}
  }
})
</script>

<style lang="scss" scoped>
.app-footer {
  position: relative;
  margin-top: 80px;
  background: linear-gradient(180deg, #f7f3ea 0%, #efe6d3 50%, #e8dcbf 100%);
  color: var(--color-text-secondary);
  padding-top: 80px;
  overflow: hidden;
}

// 顶部装饰波纹
.footer-decor {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 80px;
  pointer-events: none;
  overflow: hidden;

  .decor-svg {
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    display: block;
  }
}

.footer-inner {
  position: relative;
  z-index: 1;
  padding-bottom: 24px;
}

.footer-grid {
  display: grid;
  grid-template-columns: 1.5fr 1fr 1.2fr 1.1fr;
  gap: 48px;
  padding: 32px 0 40px;
  position: relative;
  &::after {
    content: '';
    position: absolute;
    left: 0;
    right: 0;
    bottom: 0;
    height: 1px;
    background: linear-gradient(90deg, transparent, var(--color-border) 20%, var(--color-border) 80%, transparent);
  }
}

// Brand
.footer-brand {
  .brand-row {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 18px;
  }
  .brand-text {
    display: flex;
    flex-direction: column;
    line-height: 1.2;
  }
  .brand-name {
    font-family: var(--font-serif);
    font-size: 22px;
    font-weight: 700;
    color: var(--color-ink);
    letter-spacing: 4px;
  }
  .brand-en {
    font-family: var(--font-sans);
    font-size: 10px;
    letter-spacing: 3px;
    color: var(--color-text-muted);
    margin-top: 2px;
  }
  .brand-desc {
    font-size: 13.5px;
    line-height: 1.85;
    color: var(--color-text-secondary);
    margin-bottom: 22px;
    max-width: 360px;
    font-family: var(--font-serif);
    letter-spacing: 0.5px;
  }
  .brand-stats {
    display: flex;
    align-items: center;
    gap: 14px;
    flex-wrap: wrap;
    .stat-item {
      display: flex;
      align-items: baseline;
      gap: 4px;
      &.highlight .stat-num {
        color: var(--color-primary);
      }
    }
    .stat-num {
      font-family: var(--font-serif);
      font-size: 20px;
      font-weight: 700;
      color: var(--color-ink);
      line-height: 1;
    }
    .stat-label {
      font-size: 12px;
      color: var(--color-text-muted);
      letter-spacing: 1px;
    }
    .stat-sep {
      color: var(--color-border);
      opacity: 0.6;
    }
  }
}

// Cols
.footer-col {
  .col-title {
    display: flex;
    align-items: center;
    gap: 8px;
    font-family: var(--font-serif);
    font-size: 15px;
    font-weight: 600;
    color: var(--color-ink);
    margin-bottom: 20px;
    letter-spacing: 2px;

    .title-bar {
      width: 3px;
      height: 14px;
      background: linear-gradient(180deg, var(--color-primary), var(--color-gold));
      border-radius: 2px;
    }
  }
  .col-list {
    list-style: none;
    display: flex;
    flex-direction: column;
    gap: 11px;

    li {
      font-size: 13px;
      a {
        color: var(--color-text-secondary);
        display: inline-flex;
        align-items: center;
        gap: 8px;
        transition: all 0.2s var(--ease);
        max-width: 100%;

        .link-dot {
          width: 4px;
          height: 4px;
          border-radius: 50%;
          background: var(--color-border);
          flex-shrink: 0;
          transition: all 0.2s var(--ease);
          &.empty {
            background: transparent;
            border: 1px dashed var(--color-border);
          }
        }
        .link-text {
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }
        .link-ext {
          font-size: 11px;
          opacity: 0;
          transform: translate(-4px, 1px);
          transition: all 0.2s var(--ease);
        }
        .el-icon {
          font-size: 14px;
          color: var(--color-text-muted);
        }

        &:hover {
          color: var(--color-primary);
          transform: translateX(2px);
          .link-dot {
            background: var(--color-primary);
            transform: scale(1.5);
          }
          .link-ext {
            opacity: 1;
            transform: translate(0, 1px);
          }
          .el-icon {
            color: var(--color-primary);
          }
        }
      }

      &.empty-tip {
        color: var(--color-text-muted);
        font-style: italic;
        display: inline-flex;
        align-items: center;
        gap: 8px;
      }
    }
  }
  .friend-list li a {
    max-width: 200px;
    .link-text {
      max-width: 160px;
    }
  }
}

// Bottom
.footer-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  padding-top: 22px;
  font-size: 12px;
  color: var(--color-text-muted);

  .motto {
    font-family: var(--font-serif);
    letter-spacing: 6px;
    color: var(--color-primary);
    font-weight: 500;
  }
  .copyright {
    letter-spacing: 0.5px;
  }
  .icp-tag {
    .heart {
      color: var(--color-primary);
      display: inline-block;
      animation: heartBeat 1.6s ease-in-out infinite;
    }
  }
}

@keyframes heartBeat {
  0%, 100% { transform: scale(1); }
  20% { transform: scale(1.18); }
  40% { transform: scale(0.96); }
  60% { transform: scale(1.08); }
  80% { transform: scale(1); }
}

@media (max-width: 960px) {
  .footer-grid {
    grid-template-columns: 1fr 1fr;
    gap: 32px 24px;
  }
  .footer-bottom {
    flex-direction: column;
    text-align: center;
    gap: 8px;
    .bottom-center {
      order: -1;
    }
  }
}

@media (max-width: 640px) {
  .footer-grid {
    grid-template-columns: 1fr;
    gap: 28px;
  }
  .app-footer {
    padding-top: 60px;
  }
}
</style>
