<template>
  <div class="tag-cloud">
    <router-link
      v-for="tag in tags"
      :key="tag.id"
      :to="`/tag/${tag.id}`"
      class="tag-item"
      :style="tagStyle(tag)"
    >
      <span class="tag-name">{{ tag.name }}</span>
      <span class="tag-count">{{ tag.articleCount || 0 }}</span>
    </router-link>
    <div v-if="!tags.length" class="empty">暂无标签</div>
  </div>
</template>

<script setup>
const props = defineProps({
  tags: { type: Array, default: () => [] }
})

function tagStyle(tag) {
  const count = tag.articleCount || 0
  const size = 12 + Math.min(count, 30) * 0.5
  return { fontSize: size + 'px' }
}
</script>

<style lang="scss" scoped>
.tag-cloud {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
}

.tag-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 12px;
  background: rgba(232, 195, 158, 0.18);
  color: var(--color-text);
  border: 1px solid transparent;
  border-radius: 16px;
  transition: all 0.25s var(--ease);
  font-weight: 500;

  .tag-name {
    font-family: var(--font-sans);
  }
  .tag-count {
    font-size: 11px;
    color: var(--color-text-muted);
    background: rgba(255, 255, 255, 0.6);
    padding: 0 6px;
    border-radius: 8px;
  }

  &:hover {
    background: var(--color-primary);
    color: #fff;
    transform: translateY(-2px);
    box-shadow: 0 4px 12px rgba(196, 69, 54, 0.25);

    .tag-count {
      color: #fff;
      background: rgba(255, 255, 255, 0.25);
    }
  }
}

.empty {
  color: var(--color-text-muted);
  font-size: 13px;
  padding: 16px 0;
}
</style>
