// Evict Spring Redis cache for category:list so the seeded "其他" (id=5) appears via API.
const net = require('net')

function enc(args) {
  let s = '*' + args.length + '\r\n'
  for (const a of args) {
    const b = Buffer.from(String(a))
    s += '$' + b.length + '\r\n' + b.toString() + '\r\n'
  }
  return s
}

function parseArray(buf) {
  const out = []
  let i = 0
  if (buf[i] !== '*'.charCodeAt(0)) return out
  let line = ''
  while (buf[i] !== 13) { line += String.fromCharCode(buf[i]); i++ }
  i += 2
  const n = parseInt(line.slice(1), 10)
  for (let k = 0; k < n; k++) {
    if (buf[i] === '$'.charCodeAt(0)) {
      i++
      let l = ''
      while (buf[i] !== 13) { l += String.fromCharCode(buf[i]); i++ }
      i += 2
      const len = parseInt(l, 10) // l already has no '$' (consumed by i++)
      out.push(buf.slice(i, i + len).toString())
      i += len + 2
    }
  }
  return out
}

const conn = net.createConnection({ host: '127.0.0.1', port: 6379 }, () => {
  conn.write(enc(['KEYS', 'category*']))
})

let stage = 'keys'
let buf = Buffer.alloc(0)

conn.on('data', (d) => {
  buf = Buffer.concat([buf, d])
  if (stage === 'keys') {
    const keys = parseArray(buf)
    buf = Buffer.alloc(0)
    stage = 'del'
    if (!keys.length) {
      console.log('no category* cache keys -> nothing to evict (API will read fresh DB)')
      conn.end()
      process.exit(0)
    }
    console.log('matched cache keys:', keys)
    conn.write(enc(['DEL', ...keys]))
    conn.write(enc(['QUIT']))
  } else if (stage === 'del') {
    console.log('DEL/QUIT response:', buf.toString().trim())
    conn.end()
    process.exit(0)
  }
})

conn.on('error', (e) => { console.error('error:', e.message); process.exit(1) })
