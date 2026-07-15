import { JSDOM } from 'jsdom'
import assert from 'node:assert/strict'

// 用 jsdom 提供真实 document，走 sanitizeHtml 的浏览器 DOM 路径（而非退化正则）
const dom = new JSDOM('<!DOCTYPE html><html><body></body></html>')
globalThis.document = dom.window.document
globalThis.window = dom.window

const { sanitizeHtml } = await import('../src/utils/format.js')

const cases = [
  ['无引号 onerror 属性应被移除', '<img src=x onerror=alert(1)>', (o) => assert.doesNotMatch(o, /onerror/i)],
  ['带引号 onclick 应被移除', '<a href="#" onclick="steal()">x</a>', (o) => assert.doesNotMatch(o, /onclick/i)],
  ['script 标签应整体删除', '<p>hi</p><script>alert(1)</script>', (o) => assert.doesNotMatch(o, /<script/i)],
  ['javascript: 协议应被剥离', '<a href="javascript:alert(1)">x</a>', (o) => assert.doesNotMatch(o, /javascript:/i)],
  ['安全 https 链接保留且加 noopener', '<a href="https://example.com">x</a>', (o) => { assert.match(o, /https:\/\/example\.com/); assert.match(o, /noopener/); }],
  ['img data:image 允许', '<img src="data:image/png;base64,xx">', (o) => assert.match(o, /data:image\/png/)],
  ['非 image 的 data: 应被剥离', '<img src="data:text/html,<script>1</script>">', (o) => assert.doesNotMatch(o, /data:text\/html/i)],
  ['普通标签保留', '<p>hello <strong>world</strong></p>', (o) => assert.match(o, /<strong>world<\/strong>/)],
  ['危险标签 iframe 删除', '<iframe src="evil"></iframe><p>ok</p>', (o) => { assert.doesNotMatch(o, /<iframe/i); assert.match(o, /<p>ok<\/p>/); }],
  ['嵌套事件属性也应清除', '<div><span onmouseover="x()">t</span></div>', (o) => assert.doesNotMatch(o, /onmouseover/i)],
  ['img data:image/svg+xml 应被剥离（防 SVG 脚本）', '<img src="data:image/svg+xml,<svg onload=alert(1)></svg>">', (o) => assert.doesNotMatch(o, /data:image\/svg/i)],
  ['style 属性应被剥离（防 CSS 注入）', '<p style="position:fixed;top:0">x</p>', (o) => assert.doesNotMatch(o, /style=/i)]
]

let pass = 0
for (const [name, input, check] of cases) {
  let out
  try {
    out = sanitizeHtml(input)
    check(out)
    console.log('  ✓', name)
    pass++
  } catch (e) {
    console.error('  ✗', name, '\n    输入:', input, '\n    输出:', out ?? '(无)', '\n    错误:', e.message)
    process.exitCode = 1
  }
}
console.log(`sanitizeHtml: ${pass}/${cases.length} 通过`)
