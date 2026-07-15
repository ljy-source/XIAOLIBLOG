<template>
  <div class="md-editor">
    <MdEditor
      v-model="contentValue"
      :theme="'light'"
      :preview="preview"
      :toolbars="toolbars"
      :show-code-row-number="true"
      :language="'zh-CN'"
      :placeholder="placeholder"
      style="height: 100%; width: 100%"
      @on-change="onChange"
    />
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { MdEditor } from 'md-editor-v3'

const props = defineProps({
  modelValue: { type: String, default: '' },
  preview: { type: Boolean, default: true },
  placeholder: { type: String, default: '请输入 Markdown 内容...' }
})
const emit = defineEmits(['update:modelValue', 'change'])

const contentValue = ref(props.modelValue || '')

watch(
  () => props.modelValue,
  (v) => {
    if (v !== contentValue.value) contentValue.value = v || ''
  }
)

watch(contentValue, (v) => {
  emit('update:modelValue', v)
})

const toolbars = [
  'bold',
  'underline',
  'italic',
  'strikeThrough',
  '-',
  'title',
  'sub',
  'sup',
  'quote',
  'unorderedList',
  'orderedList',
  '-',
  'code',
  'link',
  'image',
  'table',
  'codeRow',
  '-',
  'preview'
]

function onChange(value) {
  emit('change', value)
}
</script>

<style lang="scss" scoped>
.md-editor {
  width: 100%;
  height: 100%;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  overflow: hidden;
}
</style>
