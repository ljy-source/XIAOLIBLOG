<template>
  <div class="markdown-view" v-html="renderedHtml"></div>
</template>

<script setup>
import { computed } from 'vue'
import { marked } from 'marked'
import hljs from 'highlight.js'
import 'highlight.js/styles/atom-one-light.css'
import { sanitizeHtml } from '@/utils/format'

const props = defineProps({
  content: { type: String, default: '' }
})

marked.setOptions({
  gfm: true,
  breaks: false,
  headerIds: true,
  mangle: false
})

// 配置代码高亮
const renderer = new marked.Renderer()
const origCode = renderer.code.bind(renderer)
renderer.code = (code, infostring) => {
  const lang = (infostring || '').match(/\S*/)[0]
  let highlighted = code
  if (lang && hljs.getLanguage(lang)) {
    try {
      highlighted = hljs.highlight(code, { language: lang }).value
    } catch (e) {
      highlighted = code
    }
  } else {
    try {
      highlighted = hljs.highlightAuto(code).value
    } catch (e) {
      highlighted = code
    }
  }
  const cls = lang ? ` language-${lang}` : ''
  return `<pre><code class="hljs${cls}">${highlighted}</code></pre>`
}

marked.use({ renderer })

const renderedHtml = computed(() => {
  if (!props.content) return ''
  try {
    const html = marked.parse(props.content)
    return sanitizeHtml(html)
  } catch (e) {
    return sanitizeHtml(props.content)
  }
})
</script>

<style lang="scss" scoped>
.markdown-view {
  font-family: var(--font-serif);
  font-size: 16.5px;
  line-height: 1.95;
  color: var(--color-text);
  word-wrap: break-word;
}

:deep(h1),
:deep(h2),
:deep(h3),
:deep(h4),
:deep(h5),
:deep(h6) {
  font-family: var(--font-serif);
  color: var(--color-ink);
  font-weight: 700;
  margin: 1.8em 0 0.8em;
  line-height: 1.4;
  letter-spacing: 0.5px;
  scroll-margin-top: 100px;
}
:deep(h1) {
  font-size: 30px;
  text-align: center;
  margin: 1.6em 0 1em;
}
:deep(h2) {
  font-size: 24px;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--color-border);
  position: relative;
  &::before {
    content: '';
    position: absolute;
    bottom: -1px;
    left: 0;
    width: 48px;
    height: 2px;
    background: linear-gradient(90deg, var(--color-primary), var(--color-gold));
  }
}
:deep(h3) {
  font-size: 20px;
  padding-left: 14px;
  border-left: 3px solid var(--color-primary);
}
:deep(h4) { font-size: 18px; }
:deep(h5), :deep(h6) { font-size: 16px; }

:deep(p) {
  margin: 0 0 1.2em;
  letter-spacing: 0.3px;
}

:deep(a) {
  color: var(--color-primary);
  border-bottom: 1px solid rgba(196, 69, 54, 0.3);
  transition: all 0.2s var(--ease);
  padding-bottom: 1px;
  &:hover {
    color: var(--color-primary-dark);
    border-bottom-color: var(--color-primary-dark);
  }
}

:deep(strong) {
  color: var(--color-ink);
  font-weight: 700;
  background: linear-gradient(transparent 60%, rgba(232, 195, 158, 0.4) 0);
  padding: 0 2px;
}

:deep(em) {
  color: var(--color-text-secondary);
  font-family: var(--font-serif);
}

:deep(blockquote) {
  margin: 1.5em 0;
  padding: 16px 24px;
  background: linear-gradient(90deg, var(--color-bg-alt) 0%, transparent 100%);
  border-left: 4px solid var(--color-primary);
  color: var(--color-text-secondary);
  font-style: italic;
  border-radius: 0 var(--radius-md) var(--radius-md) 0;
  position: relative;
  &::before {
    content: '“';
    position: absolute;
    top: 8px;
    left: 8px;
    font-family: var(--font-display);
    font-size: 32px;
    color: var(--color-primary);
    opacity: 0.3;
    line-height: 1;
  }
  p:last-child { margin-bottom: 0; }
}

:deep(ul),
:deep(ol) {
  margin: 0 0 1.2em;
  padding-left: 1.8em;
  li {
    margin-bottom: 0.5em;
    line-height: 1.8;
    &::marker {
      color: var(--color-primary);
    }
  }
}

:deep(code) {
  font-family: var(--font-mono);
  font-size: 0.88em;
  background: var(--color-bg-alt);
  color: var(--color-primary-dark);
  padding: 2px 7px;
  border-radius: 4px;
  border: 1px solid var(--color-border-light);
  font-weight: 500;
}

:deep(pre) {
  background: #faf6ec;
  background-image: var(--paper-noise);
  background-size: 180px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  padding: 20px 24px;
  overflow-x: auto;
  margin: 1.5em 0;
  line-height: 1.65;
  font-size: 13.5px;
  position: relative;
  box-shadow: var(--shadow-inset);

  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    height: 28px;
    background: linear-gradient(180deg, rgba(232, 195, 158, 0.18) 0%, transparent 100%);
    border-radius: var(--radius-md) var(--radius-md) 0 0;
    pointer-events: none;
  }

  code {
    background: transparent;
    color: #2a2a3a;
    padding: 0;
    border: none;
    border-radius: 0;
    font-family: var(--font-mono);
  }
}

:deep(table) {
  width: 100%;
  border-collapse: collapse;
  margin: 1.5em 0;
  font-size: 14px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  overflow: hidden;
  font-family: var(--font-sans);
  th,
  td {
    border: 1px solid var(--color-border-light);
    padding: 10px 14px;
    text-align: left;
  }
  th {
    background: var(--color-bg-alt);
    font-weight: 600;
    color: var(--color-ink);
  }
  tr:nth-child(even) {
    background: rgba(244, 237, 224, 0.4);
  }
}

:deep(img) {
  max-width: 100%;
  border-radius: var(--radius-md);
  margin: 1.2em auto;
  box-shadow: var(--shadow-md);
  display: block;
}

:deep(hr) {
  border: none;
  height: 1px;
  background: linear-gradient(90deg, transparent, var(--color-border), transparent);
  margin: 2.5em 0;
}

:deep(.hljs) {
  background: transparent;
  color: #2a2a3a;
}
</style>
