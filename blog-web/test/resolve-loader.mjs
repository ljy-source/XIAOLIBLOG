import { pathToFileURL } from 'node:url'
import { existsSync } from 'node:fs'
import { join } from 'node:path'

// 测试用 ESM 解析钩子（仅本地 node 测试，不影响 Vite 生产构建）。
// 作用：dayjs 的插件子路径（如 dayjs/plugin/relativeTime）在 Node 原生 ESM 下
// 因包 exports 限制无法直接解析，这里重定向到 node_modules 中的真实文件。
export async function resolve(specifier, context, nextResolve) {
  const plugin = /^dayjs\/plugin\/([^/]+)$/.exec(specifier)
  if (plugin) {
    const candidate = join(process.cwd(), 'node_modules', 'dayjs', 'plugin', plugin[1] + '.js')
    if (existsSync(candidate)) {
      return { url: pathToFileURL(candidate).href, shortCircuit: true }
    }
  }
  const locale = /^dayjs\/locale\/([^/]+)$/.exec(specifier)
  if (locale) {
    const candidate = join(process.cwd(), 'node_modules', 'dayjs', 'locale', locale[1] + '.js')
    if (existsSync(candidate)) {
      return { url: pathToFileURL(candidate).href, shortCircuit: true }
    }
  }
  return nextResolve(specifier, context)
}
