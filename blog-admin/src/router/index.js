import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getToken, setToken, setRefreshToken, clearAuth, getUserInfo, FRONTEND_LOGIN_URL } from '@/utils/auth'
import { useUserStore } from '@/stores/user'

const DefaultLayout = () => import('@/layouts/DefaultLayout.vue')

export const menuRoutes = [
  {
    path: '/',
    name: 'Dashboard',
    title: '仪表盘',
    icon: 'Odometer',
    component: () => import('@/views/Dashboard.vue')
  },
  {
    path: '/article/list',
    name: 'ArticleList',
    title: '文章管理',
    icon: 'Document',
    component: () => import('@/views/article/List.vue')
  },
  {
    path: '/article/review',
    name: 'ArticleReview',
    title: '文章审核',
    icon: 'Bell',
    hidden: true,
    component: () => import('@/views/article/Review.vue')
  },
  {
    path: '/article/create',
    name: 'ArticleCreate',
    title: '写文章',
    icon: 'EditPen',
    hidden: true,
    component: () => import('@/views/article/Editor.vue')
  },
  {
    path: '/article/edit/:id',
    name: 'ArticleEdit',
    title: '编辑文章',
    hidden: true,
    component: () => import('@/views/article/Editor.vue')
  },
  {
    path: '/category',
    name: 'Category',
    title: '分类管理',
    icon: 'Menu',
    component: () => import('@/views/category/List.vue')
  },
  {
    path: '/tag',
    name: 'Tag',
    title: '标签管理',
    icon: 'CollectionTag',
    component: () => import('@/views/tag/List.vue')
  },
  {
    path: '/comment',
    name: 'Comment',
    title: '评论管理',
    icon: 'ChatDotRound',
    component: () => import('@/views/comment/List.vue')
  },
  {
    path: '/comment/review',
    name: 'CommentReview',
    title: '评论审核',
    icon: 'ChatDotRound',
    hidden: true,
    component: () => import('@/views/comment/Review.vue')
  },
  {
    path: '/user',
    name: 'User',
    title: '用户管理',
    icon: 'User',
    component: () => import('@/views/user/List.vue')
  },
  {
    path: '/friend-link',
    name: 'FriendLink',
    title: '友链管理',
    icon: 'Link',
    component: () => import('@/views/friend-link/List.vue')
  },
  {
    path: '/settings',
    name: 'SiteSettings',
    title: '站点设置',
    icon: 'Setting',
    component: () => import('@/views/site/Settings.vue')
  },
  {
    path: '/agent-stats',
    name: 'AgentStats',
    title: 'AI 统计',
    icon: 'MagicStick',
    component: () => import('@/views/agent/Stats.vue')
  },
  {
    path: '/log',
    name: 'Log',
    title: '日志管理',
    icon: 'Tickets',
    children: [
      {
        path: 'login',
        name: 'LoginLog',
        title: '登录日志',
        component: () => import('@/views/log/Login.vue')
      },
      {
        path: 'operation',
        name: 'OperationLog',
        title: '操作日志',
        component: () => import('@/views/log/Operation.vue')
      }
    ]
  }
]

function buildRoutes() {
  const top = []
  menuRoutes.forEach((r) => {
    if (r.children && r.children.length) {
      r.children
        .filter((c) => !c.hidden)
        .forEach((c) => {
          top.push({
            path: r.path + (c.path ? '/' + c.path : ''),
            name: c.name,
            component: c.component,
            meta: { title: c.title, icon: r.icon }
          })
        })
    } else {
      top.push({
        path: r.path,
        name: r.name,
        component: r.component,
        meta: { title: r.title, icon: r.icon }
      })
    }
  })
  // 把子路由也注册（用于直链跳转，例如 /article/edit/123）
  const all = []
  menuRoutes.forEach((r) => {
    if (r.children) {
      r.children.forEach((c) => {
        all.push({
          path: r.path + (c.path ? '/' + c.path : ''),
          name: c.name,
          component: c.component,
          meta: { title: c.title, icon: r.icon, hidden: c.hidden }
        })
      })
    } else {
      all.push({
        path: r.path,
        name: r.name,
        component: r.component,
        meta: { title: r.title, icon: r.icon }
      })
    }
  })

  return [
    {
      path: '/',
      component: DefaultLayout,
      redirect: '/',
      children: all
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/'
    }
  ]
}

const routes = buildRoutes()

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  }
})

function isAdmin() {
  const u = getUserInfo()
  if (!u) return false
  const r = u.role
  if (r === 'ADMIN' || r === 1 || r === '1') return true
  return false
}

router.beforeEach(async (to, from, next) => {
  if (to.meta?.title) {
    document.title = `${to.meta.title} · 小李日记管理后台`
  } else {
    document.title = '小李日记管理后台'
  }

  const userStore = useUserStore()

  // 会话由后端 HttpOnly Cookie 维持（Domain=localhost 与博客前台共享）。
  // 刷新页面或首次进入时本地无 userInfo，直接以 cookie 调 /me 恢复登录态。
  // 不再从 URL 读取 token（避免泄露到历史/Referer/日志）。
  if (!userStore.userInfo) {
    try {
      await userStore.refreshProfile()
    } catch (e) {
      // ignore，下面统一处理
    }
    // 后台服务不可用(网络错误)时给出明确提示, 不要误导性地跳前台登录页
    if (userStore.profileNetworkError) {
      ElMessage.error('无法连接后台服务，请确认后端已启动')
      return
    }
  }

  // 整个后台仅限管理员；未登录或非管理员统一回前台登录页
  if (!userStore.isAdmin) {
    clearAuth()
    window.location.href = FRONTEND_LOGIN_URL
    return
  }

  next()
})

export default router
