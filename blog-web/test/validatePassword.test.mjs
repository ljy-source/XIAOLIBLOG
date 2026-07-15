import assert from 'node:assert/strict'

const { validatePassword } = await import('../src/utils/format.js')

const cases = [
  ['空密码应拒绝', '', false],
  ['过短(4位)应拒绝', 'Ab1!', false],
  ['仅小写+数字(2类)应拒绝', 'abcd1234', false],
  ['3类且8位应通过', 'Abcd1234', true],
  ['含特殊符号3类应通过', 'abcdefg1!', true],
  ['超长(>32位)应拒绝', 'A1' + 'a'.repeat(40), false],
  ['仅小写+特殊(2类)应拒绝', 'abcdefg!', false]
]

let pass = 0
for (const [name, pwd, expectedValid] of cases) {
  const r = validatePassword(pwd)
  try {
    assert.equal(r.valid, expectedValid, `期望 valid=${expectedValid}，实际=${r.valid}（${r.message}）`)
    if (!expectedValid) {
      assert.ok(r.message && r.message.length > 0, '无效密码应给出提示信息')
    }
    console.log('  ✓', name)
    pass++
  } catch (e) {
    console.error('  ✗', name, '\n    错误:', e.message)
    process.exitCode = 1
  }
}
console.log(`validatePassword: ${pass}/${cases.length} 通过`)
