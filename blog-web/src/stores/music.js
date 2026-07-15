import { defineStore } from 'pinia'
import { ref, computed, watch } from 'vue'
import {
  putTrack as dbPut,
  getTrack as dbGet,
  deleteTrack as dbDel,
  clearTracks as dbClear
} from '@/utils/musicDB'

const LS_KEY = 'blog-music-state-v1'

/**
 * 曲目元数据
 *  - id: 唯一 id
 *  - name: 显示名称
 *  - source: 'local' | 'url' （本地文件存于 IndexedDB，url 存于 metadata）
 *  - url: 当 source='url' 时直接使用此 url（用户可填写 CORS 友好的直链）
 *  - artist: 艺术家
 *  - cover: 封面图（可选）
 *  - addedAt: 添加时间
 */

function loadState() {
  try {
    const raw = localStorage.getItem(LS_KEY)
    if (raw) return JSON.parse(raw)
  } catch (e) {
    /* ignore */
  }
  return null
}

function saveState(partial) {
  try {
    const cur = loadState() || {}
    const next = { ...cur, ...partial }
    localStorage.setItem(LS_KEY, JSON.stringify(next))
  } catch (e) {
    /* ignore */
  }
}

export const useMusicStore = defineStore('music', () => {
  // ======== state ========
  const playlist = ref([]) // 曲目元数据列表
  const currentId = ref(null)
  const playing = ref(false)
  const volume = ref(0.6) // 0~1
  const muted = ref(false)
  const currentTime = ref(0) // s
  const duration = ref(0) // s
  const expanded = ref(false) // 面板是否展开
  const autoPlayOnArticle = ref(false) // 进入文章时是否自动播放（默认关闭，与"安静写作角落"定位一致）
  const loopMode = ref('all') // 'all' | 'one' | 'none'

  // ======== derived ========
  const current = computed(
    () => playlist.value.find((t) => t.id === currentId.value) || null
  )
  const hasTrack = computed(() => playlist.value.length > 0)

  // ======== persistence ========
  function persistMeta() {
    saveState({
      playlist: playlist.value,
      currentId: currentId.value,
      volume: volume.value,
      muted: muted.value,
      autoPlayOnArticle: autoPlayOnArticle.value,
      loopMode: loopMode.value
    })
  }

  // 启动时恢复元数据；blob 来自 IndexedDB，需要时再读取
  async function restore() {
    const data = loadState()
    if (!data) return
    playlist.value = Array.isArray(data.playlist) ? data.playlist : []
    currentId.value = data.currentId || null
    volume.value = typeof data.volume === 'number' ? data.volume : 0.6
    muted.value = !!data.muted
    autoPlayOnArticle.value = data.autoPlayOnArticle === true
    loopMode.value = data.loopMode || 'all'
  }

  // ======== 内部：获取可播放的 url ========
  // local 类型需要从 IndexedDB 读取 blob 并创建 ObjectURL
  const _urlCache = new Map() // id -> ObjectURL
  async function resolveUrl(track) {
    if (!track) return null
    if (track.source === 'url') return track.url
    if (_urlCache.has(track.id)) return _urlCache.get(track.id)
    try {
      const rec = await dbGet(track.id)
      if (rec && rec.blob) {
        const url = URL.createObjectURL(rec.blob)
        _urlCache.set(track.id, url)
        return url
      }
    } catch (e) {
      /* ignore */
    }
    return null
  }

  function revokeUrl(id) {
    const url = _urlCache.get(id)
    if (url) {
      URL.revokeObjectURL(url)
      _urlCache.delete(id)
    }
  }

  // ======== actions ========
  function genId() {
    return 't_' + Date.now() + '_' + Math.random().toString(36).slice(2, 8)
  }

  /**
   * 添加本地音频文件
   * @param {File} file
   */
  async function addLocalFile(file) {
    if (!file) return null
    if (!/^audio\//.test(file.type) && !/\.(mp3|wav|ogg|m4a|flac|aac)$/i.test(file.name)) {
      throw new Error('请选择音频文件（mp3 / wav / ogg / m4a 等）')
    }
    const id = genId()
    const track = {
      id,
      name: file.name.replace(/\.[^.]+$/, ''),
      source: 'local',
      artist: '本地音乐',
      cover: '',
      size: file.size,
      addedAt: Date.now()
    }
    await dbPut({ id, blob: file })
    playlist.value.push(track)
    persistMeta()
    if (!currentId.value) currentId.value = id
    return track
  }

  /**
   * 添加网络直链（用户粘贴的 mp3 URL）
   */
  function addUrl({ name, url, artist = '在线音乐' }) {
    if (!url) throw new Error('请填写音乐链接')
    const id = genId()
    const track = {
      id,
      name: name || url.split('/').pop() || '在线曲目',
      source: 'url',
      url,
      artist,
      cover: '',
      addedAt: Date.now()
    }
    playlist.value.push(track)
    persistMeta()
    if (!currentId.value) currentId.value = id
    return track
  }

  async function removeTrack(id) {
    const idx = playlist.value.findIndex((t) => t.id === id)
    if (idx < 0) return
    playlist.value.splice(idx, 1)
    revokeUrl(id)
    try {
      await dbDel(id)
    } catch (e) {
      /* ignore */
    }
    if (currentId.value === id) {
      currentId.value = playlist.value[0]?.id || null
      playing.value = false
    }
    persistMeta()
  }

  async function clearAll() {
    const ids = playlist.value.map((t) => t.id)
    ids.forEach((id) => revokeUrl(id))
    playlist.value = []
    currentId.value = null
    playing.value = false
    try {
      await dbClear()
    } catch (e) {
      /* ignore */
    }
    persistMeta()
  }

  function selectTrack(id) {
    if (currentId.value === id) {
      // 已选中则切换播放
      playing.value = !playing.value
    } else {
      currentId.value = id
      playing.value = true
    }
  }

  function next() {
    if (!playlist.value.length) return
    const idx = playlist.value.findIndex((t) => t.id === currentId.value)
    let nIdx
    if (idx < 0) nIdx = 0
    else nIdx = (idx + 1) % playlist.value.length
    currentId.value = playlist.value[nIdx].id
    playing.value = true
  }

  function prev() {
    if (!playlist.value.length) return
    const idx = playlist.value.findIndex((t) => t.id === currentId.value)
    let pIdx
    if (idx <= 0) pIdx = playlist.value.length - 1
    else pIdx = idx - 1
    currentId.value = playlist.value[pIdx].id
    playing.value = true
  }

  function setPlaying(v) {
    playing.value = !!v
  }
  function setVolume(v) {
    volume.value = Math.max(0, Math.min(1, v))
    if (volume.value > 0) muted.value = false
    persistMeta()
  }
  function toggleMute() {
    muted.value = !muted.value
    persistMeta()
  }
  function setAutoPlay(v) {
    autoPlayOnArticle.value = !!v
    persistMeta()
  }
  function cycleLoop() {
    const order = ['all', 'one', 'none']
    const i = order.indexOf(loopMode.value)
    loopMode.value = order[(i + 1) % order.length]
    persistMeta()
  }
  function setExpanded(v) {
    expanded.value = !!v
  }
  function toggleExpanded() {
    expanded.value = !expanded.value
  }

  // 给 audio 元素用的时间更新
  function onTimeUpdate(t) {
    currentTime.value = t
  }
  function onDurationChange(d) {
    duration.value = d
  }
  function seekTo(t) {
    currentTime.value = t
  }

  // 自动播放触发器（由 ArticleDetail 等调用）
  async function playOnArticleEnter() {
    if (!autoPlayOnArticle.value) return
    if (!currentId.value && playlist.value.length) {
      currentId.value = playlist.value[0].id
    }
    if (currentId.value) {
      playing.value = true
    }
  }

  // 监听 current 变化时清理旧的 objectURL 缓存（防止内存泄漏）
  watch(playlist, (val) => {
    const ids = new Set(val.map((t) => t.id))
    for (const id of Array.from(_urlCache.keys())) {
      if (!ids.has(id)) revokeUrl(id)
    }
  })

  return {
    // state
    playlist,
    currentId,
    playing,
    volume,
    muted,
    currentTime,
    duration,
    expanded,
    autoPlayOnArticle,
    loopMode,
    // derived
    current,
    hasTrack,
    // actions
    restore,
    addLocalFile,
    addUrl,
    removeTrack,
    clearAll,
    selectTrack,
    next,
    prev,
    setPlaying,
    setVolume,
    toggleMute,
    setAutoPlay,
    cycleLoop,
    setExpanded,
    toggleExpanded,
    onTimeUpdate,
    onDurationChange,
    seekTo,
    playOnArticleEnter,
    resolveUrl
  }
})
