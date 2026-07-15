import { test } from 'node:test'
import assert from 'node:assert/strict'
import { validatePassword } from '../src/utils/validate.js'

test('validatePassword 拒绝空密码', () => {
  assert.equal(validatePassword('').valid, false)
})

test('validatePassword 拒绝过短密码', () => {
  assert.equal(validatePassword('123').valid, false)
})

test('validatePassword 接受合法密码', () => {
  const r = validatePassword('abc123')
  assert.equal(r.valid, true)
  assert.equal(r.message, '')
})
