<template>
  <!-- 浮动音乐播放器：固定在右下角 -->
  <div class="music-floater" :class="{ expanded: music.expanded }">
    <!-- 真正的 audio 元素：脱离 Vue 模板的响应式系统，避免不必要重建 -->
    <audio
      ref="audioEl"
      :src="audioSrc"
      :loop="music.loopMode === 'one'"
      @timeupdate="onTime"
      @durationchange="onDur"
      @ended="onEnded"
      @play="onPlayEvt"
      @pause="onPauseEvt"
      @error="onErrorEvt"
      preload="metadata"
    ></audio>

    <!-- 收起态：圆形小按钮 -->
    <button
      v-if="!music.expanded"
      class="mini-btn"
      :class="{ active: music.playing, 'no-track': !music.hasTrack }"
      :title="music.hasTrack ? (music.playing ? '暂停' : '展开播放器') : '打开音乐库'"
      @click="onMiniClick"
    >
      <span class="mini-disc" :class="{ spinning: music.playing }">
        <span class="mini-disc-inner">
          <span class="mini-dot"></span>
        </span>
      </span>
      <span v-if="!music.hasTrack" class="mini-icon">
        <el-icon><Plus /></el-icon>
      </span>
    </button>

    <!-- 展开态：完整面板 -->
    <div v-else class="panel">
      <div class="panel-head">
        <div class="head-left">
          <span class="head-mark">♪</span>
          <span class="head-title">阅读时光</span>
        </div>
        <div class="head-right">
          <button class="icon-btn" :title="loopTitle" @click="music.cycleLoop">
            <el-icon v-if="music.loopMode === 'all'"><Refresh /></el-icon>
            <el-icon v-else-if="music.loopMode === 'one'"><RefreshRight /></el-icon>
            <el-icon v-else><CircleClose /></el-icon>
          </button>
          <button class="icon-btn" :title="music.autoPlayOnArticle ? '已开启：进入文章自动播放' : '已关闭：进入文章不会自动播放'" @click="music.setAutoPlay(!music.autoPlayOnArticle)">
            <el-icon><Aim /></el-icon>
            <span v-if="music.autoPlayOnArticle" class="badge-dot"></span>
          </button>
          <button class="icon-btn" title="收起" @click="music.setExpanded(false)">
            <el-icon><ArrowDown /></el-icon>
          </button>
        </div>
      </div>

      <div class="panel-body">
        <!-- 顶部：当前曲目 / 旋转封面 -->
        <div class="now-playing">
          <div class="cover" :class="{ spinning: music.playing, empty: !music.current }">
            <div class="cover-inner">
              <span v-if="music.current" class="cover-mark">♪</span>
              <span v-else class="cover-mark">+</span>
            </div>
          </div>
          <div class="np-text">
            <div class="np-title">
              {{ music.current ? music.current.name : '还未选择音乐' }}
            </div>
            <div class="np-artist">
              {{ music.current ? (music.current.artist || '未知艺术家') : '点击下方添加你想听的歌' }}
            </div>
          </div>
        </div>

        <!-- 进度条 -->
        <div class="progress-row">
          <span class="time">{{ fmt(music.currentTime) }}</span>
          <div
            class="progress"
            ref="progressRef"
            :class="{ dragging: seeking }"
            @pointerdown="onSeekPointerDown"
            @pointermove="onSeekPointerMove"
            @pointerup="onSeekPointerUp"
            @pointercancel="onSeekPointerUp"
          >
            <div class="progress-fill" :style="{ width: progressPercent + '%' }"></div>
            <div class="progress-thumb" :style="{ left: progressPercent + '%' }"></div>
          </div>
          <span class="time">{{ fmt(music.duration) }}</span>
        </div>

        <!-- 控制按钮 -->
        <div class="controls">
          <button class="ctrl" :disabled="!music.hasTrack" @click="music.prev">
            <el-icon><DArrowLeft /></el-icon>
          </button>
          <button class="ctrl play" :disabled="!music.hasTrack" @click="togglePlay">
            <el-icon v-if="music.playing"><VideoPause /></el-icon>
            <el-icon v-else><VideoPlay /></el-icon>
          </button>
          <button class="ctrl" :disabled="!music.hasTrack" @click="music.next">
            <el-icon><DArrowRight /></el-icon>
          </button>
          <div class="volume">
            <button class="ctrl small" @click="music.toggleMute">
              <el-icon v-if="isMuted"><Mute /></el-icon>
              <el-icon v-else-if="music.volume < 0.4"><Headset /></el-icon>
              <el-icon v-else><Headset /></el-icon>
            </button>
            <el-slider
              v-model="volumeModel"
              :show-tooltip="false"
              :max="1"
              :step="0.01"
              class="vol-slider"
              @input="onVolumeInput"
            />
          </div>
        </div>

        <!-- Tab 切换：播放列表 / 添加音乐 -->
        <div class="tabs">
          <button
            v-for="t in tabs"
            :key="t.key"
            class="tab"
            :class="{ active: activeTab === t.key }"
            @click="activeTab = t.key"
          >
            <el-icon><component :is="t.icon" /></el-icon>
            <span>{{ t.label }}</span>
          </button>
        </div>

        <!-- 播放列表 -->
        <div v-if="activeTab === 'list'" class="tab-pane list-pane">
          <div v-if="!music.playlist.length" class="empty">
            <el-icon class="empty-icon"><Headset /></el-icon>
            <p>播放列表还是空的</p>
            <span>切到「添加音乐」选首歌吧</span>
          </div>
          <ul v-else class="track-list">
            <li
              v-for="(t, idx) in music.playlist"
              :key="t.id"
              class="track-item"
              :class="{ active: t.id === music.currentId, playing: t.id === music.currentId && music.playing }"
              @click="music.selectTrack(t.id)"
            >
              <span class="ti-no">{{ pad(idx + 1) }}</span>
              <div class="ti-meta">
                <div class="ti-name">{{ t.name }}</div>
                <div class="ti-sub">{{ t.artist }} · {{ t.source === 'url' ? '在线' : '本地' }}</div>
              </div>
              <button class="ti-del" @click.stop="confirmRemove(t)">
                <el-icon><Delete /></el-icon>
              </button>
            </li>
          </ul>
        </div>

        <!-- 添加音乐 -->
        <div v-else class="tab-pane add-pane">
          <div class="add-block upload-block" @click="pickFile" :class="{ dragging: dragOver }"
            @dragover.prevent="dragOver = true" @dragleave.prevent="dragOver = false"
            @drop.prevent="onDrop">
            <el-icon class="add-icon"><UploadFilled /></el-icon>
            <div class="add-title">上传本地音乐</div>
            <div class="add-desc">支持 mp3 / wav / ogg / m4a，会保存在你的浏览器里</div>
            <input
              ref="fileInput"
              type="file"
              accept="audio/*,.mp3,.wav,.ogg,.m4a,.flac,.aac"
              multiple
              hidden
              @change="onFileChange"
            />
          </div>

          <div class="add-block url-block">
            <div class="add-title">
              <el-icon><Link /></el-icon>
              <span>添加网络音乐链接</span>
            </div>
            <el-input
              v-model="urlForm.name"
              size="small"
              placeholder="曲目名（可选）"
              class="url-input"
              clearable
            />
            <el-input
              v-model="urlForm.url"
              size="small"
              placeholder="https://... 直接 mp3 地址"
              class="url-input"
              clearable
            />
            <el-button
              size="small"
              type="primary"
              class="url-btn"
              :disabled="!urlForm.url.trim()"
              @click="addUrl"
            >
              <el-icon><Plus /></el-icon>
              <span>加入播放列表</span>
            </el-button>
            <p class="url-tip">提示：链接需为可直连的音频文件（服务器需允许跨域）</p>
          </div>

          <div v-if="music.playlist.length" class="clear-row">
            <el-button size="small" type="danger" plain @click="confirmClear">
              <el-icon><Delete /></el-icon>
              <span>清空播放列表</span>
            </el-button>
          </div>
        </div>
      </div>
    </div>

    <!-- 锁屏提示：浏览器阻止自动播放 -->
    <transition name="autoplay-tip">
      <div v-if="showAutoPlayTip" class="autoplay-tip" @click="dismissTip">
        <el-icon><Headset /></el-icon>
        <span>点击这里播放音乐</span>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Plus,
  Refresh,
  RefreshRight,
  CircleClose,
  ArrowDown,
  Aim,
  DArrowLeft,
  DArrowRight,
  VideoPlay,
  VideoPause,
  Mute,
  UploadFilled,
  Link,
  Delete,
  List
} from '@element-plus/icons-vue'
import { useMusicStore } from '@/stores/music'

const route = useRoute()
const music = useMusicStore()

const audioEl = ref(null)
const audioSrc = ref('')
const fileInput = ref(null)
const progressRef = ref(null)

const activeTab = ref('list')
const dragOver = ref(false)
const seeking = ref(false)
const urlForm = ref({ name: '', url: '' })
const showAutoPlayTip = ref(false)
const autoPlayBlockedTimer = ref(null)

const tabs = [
  { key: 'list', label: '播放列表', icon: List },
  { key: 'add', label: '添加音乐', icon: Plus }
]

const loopTitle = computed(() => {
  if (music.loopMode === 'all') return '列表循环'
  if (music.loopMode === 'one') return '单曲循环'
  return '不循环'
})

const progressPercent = computed(() => {
  if (!music.duration) return 0
  return Math.min(100, Math.max(0, (music.currentTime / music.duration) * 100))
})

const isMuted = computed(() => music.muted || music.volume === 0)

// 双向绑定音量
const volumeModel = ref(music.volume)
watch(
  () => music.volume,
  (v) => {
    volumeModel.value = v
  }
)
function onVolumeInput(v) {
  music.setVolume(v)
}

// ============== 同步 audio 元素 src ==============
async function syncSrc() {
  if (!audioEl.value) return
  const t = music.current
  if (!t) {
    audioSrc.value = ''
    return
  }
  const url = await music.resolveUrl(t)
  audioSrc.value = url || ''
  // 切歌后保留播放意图
  if (music.playing) {
    try {
      await audioEl.value.play()
    } catch (e) {
      // 自动播放被阻止
      showBlockedHint()
    }
  }
}

watch(() => music.currentId, () => syncSrc(), { immediate: false })

// 播放/暂停 同步
watch(
  () => music.playing,
  async (v) => {
    const el = audioEl.value
    if (!el || !audioSrc.value) {
      if (v) showBlockedHint()
      return
    }
    try {
      if (v) {
        await el.play()
        showAutoPlayTip.value = false
      } else {
        el.pause()
      }
    } catch (e) {
      if (v) showBlockedHint()
    }
  }
)

// 音量 / 静音同步
watch(
  () => [music.volume, music.muted],
  ([v, m]) => {
    const el = audioEl.value
    if (!el) return
    el.volume = m ? 0 : v
  }
)

// ============== 事件回调 ==============
function onTime() {
  if (audioEl.value) music.onTimeUpdate(audioEl.value.currentTime || 0)
}
function onDur() {
  if (audioEl.value) music.onDurationChange(audioEl.value.duration || 0)
}
function onPlayEvt() {
  music.setPlaying(true)
}
function onPauseEvt() {
  music.setPlaying(false)
}
function onErrorEvt() {
  // 忽略空 src（无曲目时）触发的错误
  if (!audioSrc.value) return
  ElMessage.error('音频加载失败，请检查链接或文件')
  music.setPlaying(false)
}
function onEnded() {
  if (music.loopMode === 'one') return
  if (music.loopMode === 'all' || music.playlist.length > 1) {
    music.next()
  } else {
    music.setPlaying(false)
  }
}

function togglePlay() {
  if (!music.hasTrack) {
    activeTab.value = 'add'
    music.setExpanded(true)
    return
  }
  music.setPlaying(!music.playing)
}

// ============== 进度条拖拽 ==============
function doSeek(clientX) {
  if (!progressRef.value || !music.duration) return
  const rect = progressRef.value.getBoundingClientRect()
  const ratio = Math.min(1, Math.max(0, (clientX - rect.left) / rect.width))
  const t = ratio * music.duration
  if (audioEl.value) audioEl.value.currentTime = t
  music.seekTo(t)
}
function onSeekPointerDown(e) {
  if (!music.duration) return
  seeking.value = true
  doSeek(e.clientX) // 按下即跳到该位置（等价于原来的 click）
  // 捕获指针：拖动时即使移出元素也能持续收到 move/up 事件
  const el = progressRef.value
  if (el && el.setPointerCapture) {
    try { el.setPointerCapture(e.pointerId) } catch (_) { /* 老浏览器忽略 */ }
  }
}
function onSeekPointerMove(e) {
  if (!seeking.value) return
  doSeek(e.clientX)
}
function onSeekPointerUp() {
  seeking.value = false
}

// ============== 列表项操作 ==============
function pickFile() {
  fileInput.value?.click()
}
async function onFileChange(e) {
  const files = Array.from(e.target.files || [])
  if (!files.length) return
  let ok = 0
  for (const f of files) {
    try {
      await music.addLocalFile(f)
      ok++
    } catch (err) {
      ElMessage.error(err.message || `「${f.name}」添加失败`)
    }
  }
  if (ok > 0) {
    ElMessage.success(`已添加 ${ok} 首音乐`)
    activeTab.value = 'list'
    if (!music.playing) music.setPlaying(true)
  }
  e.target.value = ''
}
async function onDrop(e) {
  dragOver.value = false
  const files = Array.from(e.dataTransfer.files || [])
  if (!files.length) return
  let ok = 0
  for (const f of files) {
    try {
      await music.addLocalFile(f)
      ok++
    } catch (err) {
      ElMessage.error(err.message || `「${f.name}」添加失败`)
    }
  }
  if (ok > 0) {
    ElMessage.success(`已添加 ${ok} 首音乐`)
    activeTab.value = 'list'
  }
}

function addUrl() {
  try {
    music.addUrl({ name: urlForm.value.name.trim(), url: urlForm.value.url.trim() })
    ElMessage.success('已加入播放列表')
    urlForm.value = { name: '', url: '' }
    activeTab.value = 'list'
    if (!music.playing) music.setPlaying(true)
  } catch (err) {
    ElMessage.error(err.message || '添加失败')
  }
}

async function confirmRemove(t) {
  try {
    await ElMessageBox.confirm(`确定从播放列表移除「${t.name}」？`, '提示', {
      confirmButtonText: '移除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    music.removeTrack(t.id)
  } catch (e) {
    /* cancel */
  }
}

async function confirmClear() {
  try {
    await ElMessageBox.confirm('确定清空整个播放列表？此操作无法恢复', '提示', {
      confirmButtonText: '清空',
      cancelButtonText: '取消',
      type: 'warning'
    })
    music.clearAll()
    ElMessage.success('已清空')
    activeTab.value = 'add'
  } catch (e) {
    /* cancel */
  }
}

// ============== 缩略态交互 ==============
// 双态点击：
//   - 未播放状态：展开面板（让用户看到完整控制界面）
//   - 正在播放：切换暂停/播放（方便快速控制）
function onMiniClick() {
  if (!music.hasTrack) {
    music.setExpanded(true)
    activeTab.value = 'add'
    return
  }
  if (!music.playing) {
    // 未播放时点击 → 展开面板，而不是直接开始播放
    music.setExpanded(true)
    return
  }
  // 播放中点击 → 切换暂停/播放
  togglePlay()
}

function showBlockedHint() {
  if (autoPlayBlockedTimer.value) return
  showAutoPlayTip.value = true
  if (autoPlayBlockedTimer.value) clearTimeout(autoPlayBlockedTimer.value)
  autoPlayBlockedTimer.value = setTimeout(() => {
    showAutoPlayTip.value = false
    autoPlayBlockedTimer.value = null
  }, 4500)
}
function dismissTip() {
  showAutoPlayTip.value = false
  togglePlay()
}

// ============== 进入文章时尝试自动播放 ==============
watch(
  () => route.fullPath,
  (p) => {
    if (/^\/article\//.test(p)) {
      music.playOnArticleEnter()
    }
  }
)

// ============== util ==============
function fmt(s) {
  if (!s || isNaN(s)) return '00:00'
  const m = Math.floor(s / 60)
  const ss = Math.floor(s % 60)
  return `${pad(m)}:${pad(ss)}`
}
function pad(n) {
  return n < 10 ? '0' + n : '' + n
}

// ============== lifecycle ==============
onMounted(async () => {
  await music.restore()
  await nextTick()
  if (audioEl.value) {
    audioEl.value.volume = music.muted ? 0 : music.volume
  }
  await syncSrc()
  // 首次进入若是文章页，尝试播放
  if (/^\/article\//.test(route.path)) {
    music.playOnArticleEnter()
  }
})
onBeforeUnmount(() => {
  if (autoPlayBlockedTimer.value) {
    clearTimeout(autoPlayBlockedTimer.value)
    autoPlayBlockedTimer.value = null
  }
})
</script>

<style lang="scss" scoped>
.music-floater {
  position: fixed;
  right: 24px;
  bottom: 24px;
  z-index: var(--z-music);
  font-family: var(--font-sans);

  // 收起态的小圆按钮
  .mini-btn {
    position: relative;
    width: 56px;
    height: 56px;
    border-radius: 50%;
    background: linear-gradient(135deg, #fff 0%, #f4ede0 100%);
    border: 1px solid var(--color-border);
    box-shadow: 0 8px 24px rgba(26, 26, 46, 0.14);
    cursor: pointer;
    overflow: hidden;
    transition: transform 0.25s var(--ease-out), box-shadow 0.25s var(--ease-out);
    display: flex;
    align-items: center;
    justify-content: center;

    &:hover {
      transform: translateY(-2px) scale(1.04);
      box-shadow: 0 12px 32px rgba(196, 69, 54, 0.22);
    }

    &.active {
      background: linear-gradient(135deg, var(--color-primary) 0%, var(--color-primary-light) 100%);
      border-color: var(--color-primary);
    }

    &.no-track {
      background: linear-gradient(135deg, var(--color-accent) 0%, var(--color-accent-light) 100%);
    }

    .mini-disc {
      width: 36px;
      height: 36px;
      border-radius: 50%;
      background: #1a1a2e;
      display: flex;
      align-items: center;
      justify-content: center;
      box-shadow: inset 0 0 0 2px rgba(255, 255, 255, 0.08);
      position: relative;
      &.spinning {
        animation: spin 6s linear infinite;
      }
      .mini-disc-inner {
        position: absolute;
        inset: 4px;
        border-radius: 50%;
        background: radial-gradient(circle at center, #2d2d44 0%, #1a1a2e 70%);
        display: flex;
        align-items: center;
        justify-content: center;
        &::before {
          content: '';
          position: absolute;
          inset: 0;
          border-radius: 50%;
          background: repeating-radial-gradient(
            circle at center,
            transparent 0,
            transparent 2px,
            rgba(255, 255, 255, 0.04) 2px,
            rgba(255, 255, 255, 0.04) 3px
          );
        }
      }
      .mini-dot {
        position: relative;
        z-index: 1;
        width: 8px;
        height: 8px;
        border-radius: 50%;
        background: var(--color-primary);
        box-shadow: 0 0 0 2px rgba(255, 255, 255, 0.4);
      }
    }
    .mini-icon {
      position: absolute;
      right: -2px;
      bottom: -2px;
      width: 22px;
      height: 22px;
      border-radius: 50%;
      background: var(--color-primary);
      color: #fff;
      font-size: 14px;
      display: flex;
      align-items: center;
      justify-content: center;
      box-shadow: 0 2px 8px rgba(196, 69, 54, 0.4);
      border: 2px solid #fff;
    }
  }

  // 展开态
  .panel {
    width: 360px;
    max-width: calc(100vw - 48px);
    background: linear-gradient(180deg, #fff 0%, #fdfaf3 100%);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-lg);
    box-shadow: 0 18px 60px rgba(26, 26, 46, 0.18);
    overflow: hidden;
    position: relative;
    backdrop-filter: blur(20px);

    &::before {
      content: '';
      position: absolute;
      inset: 0;
      background-image: var(--paper-noise);
      background-size: 200px;
      opacity: 0.35;
      pointer-events: none;
      mix-blend-mode: multiply;
    }

    > * {
      position: relative;
      z-index: 1;
    }
  }

  .panel-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 14px 16px;
    border-bottom: 1px solid var(--color-border-light);

    .head-left {
      display: flex;
      align-items: center;
      gap: 8px;
      color: var(--color-ink);

      .head-mark {
        font-size: 18px;
        color: var(--color-primary);
      }
      .head-title {
        font-family: var(--font-serif);
        font-size: 15px;
        font-weight: 600;
        letter-spacing: 1.5px;
      }
    }

    .head-right {
      display: flex;
      align-items: center;
      gap: 4px;

      .icon-btn {
        position: relative;
        width: 30px;
        height: 30px;
        border-radius: 8px;
        color: var(--color-text-secondary);
        background: transparent;
        display: inline-flex;
        align-items: center;
        justify-content: center;
        font-size: 15px;
        transition: all 0.2s var(--ease);
        cursor: pointer;

        &:hover {
          background: rgba(196, 69, 54, 0.08);
          color: var(--color-primary);
        }

        .badge-dot {
          position: absolute;
          top: 6px;
          right: 6px;
          width: 6px;
          height: 6px;
          border-radius: 50%;
          background: var(--color-primary);
          box-shadow: 0 0 0 2px #fff;
        }
      }
    }
  }

  .panel-body {
    padding: 16px;
  }

  .now-playing {
    display: flex;
    align-items: center;
    gap: 14px;
    margin-bottom: 14px;

    .cover {
      flex-shrink: 0;
      width: 64px;
      height: 64px;
      border-radius: 50%;
      background: linear-gradient(135deg, #1a1a2e 0%, #2d2d44 100%);
      display: flex;
      align-items: center;
      justify-content: center;
      box-shadow: 0 6px 18px rgba(26, 26, 46, 0.2);
      position: relative;

      &.spinning {
        animation: spin 8s linear infinite;
      }

      .cover-inner {
        width: 38px;
        height: 38px;
        border-radius: 50%;
        background: radial-gradient(circle at center, #2d2d44 0%, #1a1a2e 70%);
        display: flex;
        align-items: center;
        justify-content: center;
        &::before {
          content: '';
          position: absolute;
          inset: 8px;
          border-radius: 50%;
          background: repeating-radial-gradient(
            circle at center,
            transparent 0,
            transparent 2px,
            rgba(255, 255, 255, 0.04) 2px,
            rgba(255, 255, 255, 0.04) 3px
          );
        }
        .cover-mark {
          position: relative;
          z-index: 1;
          font-size: 16px;
          color: var(--color-primary);
          text-shadow: 0 0 6px rgba(196, 69, 54, 0.4);
        }
      }

      &.empty {
        background: linear-gradient(135deg, var(--color-bg-alt) 0%, var(--color-bg-deep) 100%);
        box-shadow: none;
        border: 1px dashed var(--color-border);
        .cover-mark {
          color: var(--color-text-muted);
          text-shadow: none;
        }
      }
    }

    .np-text {
      flex: 1;
      min-width: 0;
    }
    .np-title {
      font-family: var(--font-serif);
      font-size: 15px;
      font-weight: 600;
      color: var(--color-ink);
      letter-spacing: 0.5px;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
    .np-artist {
      font-size: 12px;
      color: var(--color-text-muted);
      margin-top: 4px;
      letter-spacing: 0.5px;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .progress-row {
    display: flex;
    align-items: center;
    gap: 8px;
    font-family: var(--font-mono);
    font-size: 11px;
    color: var(--color-text-muted);
    margin-bottom: 12px;

    .time {
      flex-shrink: 0;
      min-width: 36px;
    }

    .progress {
      flex: 1;
      height: 4px;
      background: var(--color-bg-alt);
      border-radius: 2px;
      cursor: pointer;
      position: relative;
      transition: height 0.15s var(--ease);
      user-select: none;
      touch-action: none;

      &:hover,
      &.dragging {
        height: 6px;
        .progress-thumb {
          opacity: 1;
        }
      }

      .progress-fill {
        position: absolute;
        top: 0;
        left: 0;
        height: 100%;
        background: linear-gradient(90deg, var(--color-primary), var(--color-gold));
        border-radius: 2px;
        transition: width 0.1s linear;
      }
      .progress-thumb {
        position: absolute;
        top: 50%;
        width: 10px;
        height: 10px;
        background: #fff;
        border: 2px solid var(--color-primary);
        border-radius: 50%;
        transform: translate(-50%, -50%);
        opacity: 0;
        transition: opacity 0.15s var(--ease);
        box-shadow: 0 2px 6px rgba(196, 69, 54, 0.3);
      }
    }
  }

  .controls {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 14px;

    .ctrl {
      width: 36px;
      height: 36px;
      border-radius: 50%;
      background: rgba(255, 255, 255, 0.7);
      border: 1px solid var(--color-border-light);
      color: var(--color-text);
      display: inline-flex;
      align-items: center;
      justify-content: center;
      font-size: 16px;
      cursor: pointer;
      transition: all 0.2s var(--ease-out);

      &:hover:not(:disabled) {
        background: var(--color-primary);
        color: #fff;
        border-color: var(--color-primary);
        transform: translateY(-1px);
      }

      &:disabled {
        opacity: 0.4;
        cursor: not-allowed;
      }

      &.play {
        width: 46px;
        height: 46px;
        background: linear-gradient(135deg, var(--color-primary), var(--color-primary-dark));
        color: #fff;
        border-color: var(--color-primary);
        font-size: 20px;
        box-shadow: 0 6px 18px rgba(196, 69, 54, 0.3);

        &:hover:not(:disabled) {
          transform: translateY(-2px) scale(1.05);
          box-shadow: 0 10px 24px rgba(196, 69, 54, 0.42);
        }
      }

      &.small {
        width: 30px;
        height: 30px;
        font-size: 14px;
        background: transparent;
        border: none;
      }
    }

    .volume {
      margin-left: auto;
      display: flex;
      align-items: center;
      gap: 4px;
      width: 130px;

      .vol-slider {
        flex: 1;
        :deep(.el-slider__runway) {
          height: 4px;
          background: var(--color-bg-alt);
        }
        :deep(.el-slider__bar) {
          background: linear-gradient(90deg, var(--color-primary), var(--color-gold));
          height: 4px;
        }
        :deep(.el-slider__button) {
          width: 10px;
          height: 10px;
          border: 2px solid var(--color-primary);
        }
      }
    }
  }

  .tabs {
    display: flex;
    gap: 4px;
    padding: 4px;
    background: var(--color-bg-alt);
    border-radius: 10px;
    margin-bottom: 12px;

    .tab {
      flex: 1;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      gap: 4px;
      height: 32px;
      border-radius: 7px;
      background: transparent;
      color: var(--color-text-secondary);
      font-size: 12.5px;
      cursor: pointer;
      transition: all 0.2s var(--ease);
      letter-spacing: 0.5px;

      &:hover {
        color: var(--color-primary);
      }
      &.active {
        background: #fff;
        color: var(--color-primary);
        font-weight: 600;
        box-shadow: 0 2px 6px rgba(26, 26, 46, 0.06);
      }
    }
  }

  .tab-pane {
    min-height: 140px;
  }

  .list-pane {
    max-height: 220px;
    overflow-y: auto;
    margin: 0 -4px;
    padding: 0 4px;

    .empty {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      padding: 28px 12px;
      color: var(--color-text-muted);
      font-size: 13px;
      .empty-icon {
        font-size: 32px;
        margin-bottom: 8px;
        opacity: 0.5;
      }
      p {
        font-family: var(--font-serif);
        font-size: 14px;
        color: var(--color-text-secondary);
        margin-bottom: 4px;
      }
      span {
        font-size: 12px;
      }
    }

    .track-list {
      list-style: none;
      padding: 0;
      margin: 0;
    }
    .track-item {
      display: flex;
      align-items: center;
      gap: 10px;
      padding: 8px 10px;
      border-radius: 8px;
      cursor: pointer;
      transition: all 0.15s var(--ease);

      &:hover {
        background: rgba(196, 69, 54, 0.06);

        .ti-del {
          opacity: 1;
        }
      }

      &.active {
        background: rgba(196, 69, 54, 0.1);
        .ti-name {
          color: var(--color-primary);
          font-weight: 600;
        }
      }

      .ti-no {
        width: 22px;
        font-family: var(--font-mono);
        font-size: 11px;
        color: var(--color-text-muted);
        text-align: center;
        flex-shrink: 0;
      }
      .ti-meta {
        flex: 1;
        min-width: 0;
      }
      .ti-name {
        font-size: 13.5px;
        color: var(--color-ink);
        font-family: var(--font-serif);
        letter-spacing: 0.3px;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
      .ti-sub {
        font-size: 11px;
        color: var(--color-text-muted);
        margin-top: 2px;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
      .ti-del {
        opacity: 0;
        background: transparent;
        border: none;
        color: var(--color-text-muted);
        width: 24px;
        height: 24px;
        border-radius: 6px;
        display: inline-flex;
        align-items: center;
        justify-content: center;
        font-size: 13px;
        cursor: pointer;
        transition: all 0.15s var(--ease);
        flex-shrink: 0;
        &:hover {
          color: var(--color-primary);
          background: rgba(196, 69, 54, 0.1);
        }
      }
    }
  }

  .add-pane {
    display: flex;
    flex-direction: column;
    gap: 12px;

    .add-block {
      border: 1px dashed var(--color-border);
      border-radius: var(--radius-md);
      padding: 18px 14px;
      text-align: center;
      transition: all 0.2s var(--ease);
      background: rgba(255, 255, 255, 0.5);
    }
    .upload-block {
      cursor: pointer;
      &:hover,
      &.dragging {
        border-color: var(--color-primary);
        background: rgba(196, 69, 54, 0.04);
        transform: translateY(-1px);
      }
      .add-icon {
        font-size: 28px;
        color: var(--color-primary);
        margin-bottom: 6px;
      }
      .add-title {
        font-family: var(--font-serif);
        font-size: 14px;
        font-weight: 600;
        color: var(--color-ink);
        margin-bottom: 4px;
        letter-spacing: 0.5px;
      }
      .add-desc {
        font-size: 11.5px;
        color: var(--color-text-muted);
        letter-spacing: 0.3px;
      }
    }
    .url-block {
      text-align: left;
      .add-title {
        display: flex;
        align-items: center;
        gap: 6px;
        font-family: var(--font-serif);
        font-size: 13.5px;
        font-weight: 600;
        color: var(--color-ink);
        margin-bottom: 8px;
        letter-spacing: 0.5px;
        .el-icon {
          color: var(--color-primary);
        }
      }
      .url-input {
        margin-bottom: 8px;
        :deep(.el-input__wrapper) {
          background: #fff;
        }
      }
      .url-btn {
        width: 100%;
      }
      .url-tip {
        font-size: 11px;
        color: var(--color-text-muted);
        margin-top: 6px;
        letter-spacing: 0.3px;
      }
    }
    .clear-row {
      text-align: right;
    }
  }

  .autoplay-tip {
    position: absolute;
    right: 70px;
    bottom: 14px;
    display: inline-flex;
    align-items: center;
    gap: 6px;
    padding: 8px 14px;
    background: linear-gradient(135deg, var(--color-primary), var(--color-primary-dark));
    color: #fff;
    font-size: 12.5px;
    letter-spacing: 1px;
    border-radius: 20px;
    box-shadow: 0 8px 24px rgba(196, 69, 54, 0.32);
    cursor: pointer;
    white-space: nowrap;
    user-select: none;

    &::after {
      content: '';
      position: absolute;
      right: -6px;
      top: 50%;
      transform: translateY(-50%);
      border: 6px solid transparent;
      border-left-color: var(--color-primary-dark);
    }
  }
}

.autoplay-tip-enter-active,
.autoplay-tip-leave-active {
  transition: opacity 0.25s var(--ease), transform 0.25s var(--ease-out);
}
.autoplay-tip-enter-from,
.autoplay-tip-leave-to {
  opacity: 0;
  transform: translateX(8px);
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

@media (max-width: 480px) {
  .music-floater {
    right: 16px;
    bottom: 16px;
    .panel {
      width: calc(100vw - 32px);
    }
    .autoplay-tip {
      right: 60px;
      bottom: 8px;
    }
  }
}
</style>
