// 密码强度校验工具（与 blog-web 保持一致）
export function validatePassword(password) {
  if (!password || typeof password !== 'string') {
    return { valid: false, message: '请输入密码' }
  }
  if (password.length < 6 || password.length > 20) {
    return { valid: false, message: '密码长度需为 6-20 位' }
  }
  return { valid: true, message: '' }
}
