import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

import App from './App.vue'
import router from './router'
import './styles/index.scss'

import { useUserStore } from './stores/user'
import { useSiteStore } from './stores/site'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)
app.use(router)
app.use(ElementPlus, { locale: zhCn })

// 全局错误边界：捕获组件渲染/生命周期中的未处理异常，避免整页白屏
app.config.errorHandler = (err, instance, info) => {
  console.error('[全局错误]', err, info)
}

// 全局注册图标
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

// 启动：拉取站点配置 & 用户信息
const userStore = useUserStore()
const siteStore = useSiteStore()

Promise.all([
  siteStore.fetchAll().catch(() => null),
  userStore.refreshProfile().catch(() => null)
]).finally(() => {
  app.mount('#app')
})
