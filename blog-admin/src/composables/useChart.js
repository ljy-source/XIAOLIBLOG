import { onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import * as echarts from 'echarts'

/**
 * 通用图表 composable
 * @param {import('vue').Ref<HTMLElement>} elRef
 * @param {import('vue').Ref<echarts.EChartsCoreOption> | () => echarts.EChartsCoreOption} optionGetter
 */
export function useChart(elRef, optionGetter) {
  let instance = null
  let observer = null

  function init() {
    if (!elRef.value) return
    instance = echarts.init(elRef.value)
    update()
    if (typeof ResizeObserver !== 'undefined') {
      observer = new ResizeObserver(() => instance && instance.resize())
      observer.observe(elRef.value)
    } else {
      window.addEventListener('resize', resize)
    }
  }

  function resize() {
    if (instance) instance.resize()
  }

  function update() {
    if (!instance) return
    const opt = typeof optionGetter === 'function' ? optionGetter() : optionGetter?.value
    if (opt) instance.setOption(opt, true)
  }

  onMounted(() => {
    nextTick(init)
  })

  onBeforeUnmount(() => {
    if (observer && elRef.value) observer.unobserve(elRef.value)
    observer = null
    if (instance) {
      instance.dispose()
      instance = null
    }
    window.removeEventListener('resize', resize)
  })

  if (typeof optionGetter === 'function') {
    watch(optionGetter, update)
  } else if (optionGetter) {
    watch(optionGetter, update, { deep: true })
  }

  return { resize, update }
}
