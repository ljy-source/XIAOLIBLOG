import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const DefaultLayout = () => import('@/layouts/DefaultLayout.vue')

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录', noAuth: true }
  },
  {
    path: '/',
    component: DefaultLayout,
    children: [
      {
        path: '',
        name: 'Home',
        component: () => import('@/views/Home.vue'),
        meta: { title: '首页' }
      },
      {
        path: 'article/:id',
        name: 'ArticleDetail',
        component: () => import('@/views/ArticleDetail.vue'),
        meta: { title: '文章详情' }
      },
      {
        path: 'category/:id',
        name: 'CategoryArticles',
        component: () => import('@/views/CategoryArticles.vue'),
        meta: { title: '分类' }
      },
      {
        path: 'tag/:id',
        name: 'TagArticles',
        component: () => import('@/views/TagArticles.vue'),
        meta: { title: '标签' }
      },
      {
        path: 'archive',
        name: 'Archive',
        component: () => import('@/views/Archive.vue'),
        meta: { title: '归档' }
      },
      {
        path: 'search',
        name: 'Search',
        component: () => import('@/views/Search.vue'),
        meta: { title: '搜索' }
      },
      {
        path: 'about',
        name: 'About',
        component: () => import('@/views/About.vue'),
        meta: { title: '关于' }
      },
      {
        path: 'sitemap',
        name: 'Sitemap',
        component: () => import('@/views/Sitemap.vue'),
        meta: { title: '站点地图' }
      },
      {
        path: 'notifications',
        name: 'Notifications',
        component: () => import('@/views/Notifications.vue'),
        meta: { title: '通知中心', requireAuth: true }
      },
      {
        path: 'user/:id',
        name: 'UserPage',
        component: () => import('@/views/UserPage.vue'),
        meta: { title: '作者主页' }
      },
      {
        path: 'post/create',
        name: 'PostEditor',
        component: () => import('@/views/PostEditor.vue'),
        meta: { title: '发布帖子', requireAuth: true }
      },
      {
        path: 'post/edit/:id',
        name: 'PostEdit',
        component: () => import('@/views/PostEditor.vue'),
        meta: { title: '编辑帖子', requireAuth: true }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/Profile.vue'),
        meta: { title: '个人中心', requireAuth: true }
      },
      {
        path: 'profile/posts',
        name: 'MyPosts',
        component: () => import('@/views/Profile.vue'),
        meta: { title: '我的帖子', requireAuth: true }
      },
      {
        path: 'profile/likes',
        name: 'MyLikes',
        component: () => import('@/views/Profile.vue'),
        meta: { title: '我的点赞', requireAuth: true }
      },
      {
        path: 'profile/collects',
        name: 'MyCollects',
        component: () => import('@/views/Profile.vue'),
        meta: { title: '我的收藏', requireAuth: true }
      },
      {
        path: 'profile/comments',
        name: 'MyComments',
        component: () => import('@/views/Profile.vue'),
        meta: { title: '我的评论', requireAuth: true }
      },
      {
        path: 'profile/password',
        name: 'ChangePassword',
        component: () => import('@/views/ChangePassword.vue'),
        meta: { title: '修改密码', requireAuth: true }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/NotFound.vue'),
    meta: { title: '页面未找到' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, savedPosition) {
    // 浏览器前进/后退时还原滚动位置，体验更自然
    if (savedPosition) {
      return savedPosition
    }
    return { top: 0 }
  }
})

router.beforeEach(async (to, from, next) => {
  if (to.meta?.title) {
    document.title = `${to.meta.title} · 小李日记`
  } else {
    document.title = '小李日记'
  }
  const userStore = useUserStore()
  if (to.meta?.requireAuth) {
    // 会话由 HttpOnly Cookie 维持；刷新页面后内存态丢失，先以 cookie 调 /me 恢复
    if (!userStore.userInfo) {
      try {
        await userStore.refreshProfile()
      } catch (e) {
        next({ path: '/login', query: { redirect: to.fullPath } })
        return
      }
    }
    if (!userStore.userInfo) {
      next({ path: '/login', query: { redirect: to.fullPath } })
      return
    }
  }
  next()
})

export default router
