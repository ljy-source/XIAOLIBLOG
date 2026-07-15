import { defineStore } from 'pinia'
import { ref, watch } from 'vue'

const COLLAPSED_KEY = 'blog_admin_sidebar_collapsed'

function readCollapsed() {
  try {
    return localStorage.getItem(COLLAPSED_KEY) === '1'
  } catch (e) {
    return false
  }
}

export const useAppStore = defineStore('app', () => {
  const sidebarCollapsed = ref(readCollapsed())

  watch(
    sidebarCollapsed,
    (val) => {
      try {
        localStorage.setItem(COLLAPSED_KEY, val ? '1' : '0')
      } catch (e) {
        /* ignore */
      }
    },
    { immediate: false }
  )

  function toggleSidebar() {
    sidebarCollapsed.value = !sidebarCollapsed.value
  }

  return { sidebarCollapsed, toggleSidebar }
})
