/**
 * 轻量级 IndexedDB 封装，用于持久化用户上传的音频文件
 * 数据库名: blog-music, store: tracks
 */
const DB_NAME = 'blog-music'
const DB_VERSION = 1
const STORE_NAME = 'tracks'

let dbPromise = null

function openDB() {
  if (dbPromise) return dbPromise
  dbPromise = new Promise((resolve, reject) => {
    const req = indexedDB.open(DB_NAME, DB_VERSION)
    req.onupgradeneeded = () => {
      const db = req.result
      if (!db.objectStoreNames.contains(STORE_NAME)) {
        db.createObjectStore(STORE_NAME, { keyPath: 'id' })
      }
    }
    req.onsuccess = () => resolve(req.result)
    req.onerror = () => reject(req.error)
  })
  return dbPromise
}

function txStore(mode) {
  return openDB().then((db) => db.transaction(STORE_NAME, mode).objectStore(STORE_NAME))
}

function reqToPromise(req) {
  return new Promise((resolve, reject) => {
    req.onsuccess = () => resolve(req.result)
    req.onerror = () => reject(req.error)
  })
}

export async function putTrack(track) {
  const store = await txStore('readwrite')
  return reqToPromise(store.put(track))
}

export async function getTrack(id) {
  const store = await txStore('readonly')
  return reqToPromise(store.get(id))
}

export async function deleteTrack(id) {
  const store = await txStore('readwrite')
  return reqToPromise(store.delete(id))
}

export async function getAllTracks() {
  const store = await txStore('readonly')
  return reqToPromise(store.getAll())
}

export async function clearTracks() {
  const store = await txStore('readwrite')
  return reqToPromise(store.clear())
}
