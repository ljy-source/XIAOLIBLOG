<template>
  <div class="chart-card">
    <div class="chart-card__header">
      <div class="title">
        <slot name="title">{{ title }}</slot>
      </div>
      <div class="extra">
        <slot name="extra" />
      </div>
    </div>
    <div ref="chartRef" class="chart-card__body" :style="{ height: height }"></div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useChart } from '@/composables/useChart'

const props = defineProps({
  title: { type: String, default: '' },
  option: { type: Object, required: true },
  height: { type: String, default: '320px' }
})

const chartRef = ref(null)
useChart(chartRef, () => props.option)
</script>

<style lang="scss" scoped>
@use '@/styles/variables.scss' as *;

.chart-card {
  background: #fff;
  border-radius: $card-radius;
  box-shadow: $card-shadow;
  padding: 18px 20px 12px;
  display: flex;
  flex-direction: column;
  height: 100%;
  &__header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 8px;
    .title {
      font-weight: 600;
      font-size: 15px;
      color: $text-primary;
    }
  }
  &__body {
    width: 100%;
    flex: 1;
    min-height: 0;
  }
}
</style>
