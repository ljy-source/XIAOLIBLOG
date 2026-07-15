<template>
  <div class="login-page">
    <div class="login-container">
      <div class="brand-side">
        <div class="brand-inner">
          <h1 class="brand-name">小李日记</h1>
          <p class="brand-tag">一处安静的写作角落</p>
          <ul class="brand-points">
            <li><el-icon><EditPen /></el-icon> 记录所学与所思</li>
            <li><el-icon><Connection /></el-icon> 与同好深度交流</li>
            <li><el-icon><Star /></el-icon> 收藏喜欢的内容</li>
          </ul>
        </div>
      </div>

      <div class="form-side">
        <el-tabs v-model="tab" class="login-tabs" stretch>
          <!-- 登录 Tab -->
          <el-tab-pane label="登录" name="login">
            <!-- 登录模式切换 -->
            <div class="login-mode-switch">
              <el-radio-group v-model="loginMode" size="small">
                <el-radio-button value="password">密码登录</el-radio-button>
                <el-radio-button value="email">邮箱登录</el-radio-button>
              </el-radio-group>
            </div>

            <!-- 密码登录表单 -->
            <el-form
              v-if="loginMode === 'password'"
              ref="loginFormRef"
              :model="loginForm"
              :rules="loginRules"
              label-position="top"
              size="large"
              @keyup.enter="onPasswordLogin"
            >
              <el-form-item label="用户名" prop="username">
                <el-input v-model="loginForm.username" placeholder="请输入用户名" clearable>
                  <template #prefix><el-icon><User /></el-icon></template>
                </el-input>
              </el-form-item>
              <el-form-item label="密码" prop="password">
                <el-input
                  v-model="loginForm.password"
                  type="password"
                  placeholder="请输入密码"
                  show-password
                  clearable
                >
                  <template #prefix><el-icon><Lock /></el-icon></template>
                </el-input>
              </el-form-item>
              <el-button
                type="primary"
                size="large"
                :loading="submitting"
                class="submit-btn"
                @click="onPasswordLogin"
              >
                登 录
              </el-button>
            </el-form>

            <!-- 邮箱验证码登录表单 -->
            <el-form
              v-else
              ref="emailLoginFormRef"
              :model="emailLoginForm"
              :rules="emailLoginRules"
              label-position="top"
              size="large"
              @keyup.enter="onEmailLogin"
            >
              <el-form-item label="邮箱" prop="email">
                <el-input v-model="emailLoginForm.email" placeholder="请输入邮箱" clearable>
                  <template #prefix><el-icon><Message /></el-icon></template>
                </el-input>
              </el-form-item>
              <el-form-item label="验证码" prop="code">
                <div class="code-input-row">
                  <el-input
                    v-model="emailLoginForm.code"
                    placeholder="6位验证码"
                    maxlength="6"
                    clearable
                  >
                    <template #prefix><el-icon><Key /></el-icon></template>
                  </el-input>
                  <el-button
                    :disabled="emailLoginCooldown > 0 || !emailLoginForm.email"
                    :loading="sendingCode"
                    size="large"
                    class="send-code-btn"
                    @click="sendLoginCode"
                  >
                    {{ emailLoginCooldown > 0 ? `${emailLoginCooldown}s` : '发送验证码' }}
                  </el-button>
                </div>
              </el-form-item>
              <el-button
                type="primary"
                size="large"
                :loading="submitting"
                class="submit-btn"
                @click="onEmailLogin"
              >
                登 录
              </el-button>
            </el-form>
          </el-tab-pane>

          <!-- 注册 Tab -->
          <el-tab-pane v-if="allowRegister" label="注册" name="register">
            <el-form
              ref="registerFormRef"
              :model="registerForm"
              :rules="registerRules"
              label-position="top"
              size="large"
            >
              <el-form-item label="用户名" prop="username">
                <el-input v-model="registerForm.username" placeholder="3-20 个字符" clearable>
                  <template #prefix><el-icon><User /></el-icon></template>
                </el-input>
              </el-form-item>
              <el-form-item label="昵称" prop="nickname">
                <el-input v-model="registerForm.nickname" placeholder="显示用昵称" clearable />
              </el-form-item>
              <el-form-item label="邮箱（必填）" prop="email">
                <el-input v-model="registerForm.email" placeholder="请输入邮箱" clearable>
                  <template #prefix><el-icon><Message /></el-icon></template>
                </el-input>
              </el-form-item>
              <el-form-item label="邮箱验证码" prop="emailCode">
                <div class="code-input-row">
                  <el-input
                    v-model="registerForm.emailCode"
                    placeholder="6位验证码"
                    maxlength="6"
                    clearable
                  >
                    <template #prefix><el-icon><Key /></el-icon></template>
                  </el-input>
                  <el-button
                    :disabled="registerCooldown > 0 || !registerForm.email"
                    :loading="sendingCode"
                    size="large"
                    class="send-code-btn"
                    @click="sendRegisterCode"
                  >
                    {{ registerCooldown > 0 ? `${registerCooldown}s` : '发送验证码' }}
                  </el-button>
                </div>
              </el-form-item>
              <el-form-item label="密码" prop="password">
                <el-input
                  v-model="registerForm.password"
                  type="password"
                  placeholder="8-32位，至少包含3类字符"
                  show-password
                  @input="onPasswordInput"
                >
                  <template #prefix><el-icon><Lock /></el-icon></template>
                </el-input>
                <div v-if="passwordHint" class="password-hint">{{ passwordHint }}</div>
              </el-form-item>
              <el-form-item label="确认密码" prop="confirm">
                <el-input
                  v-model="registerForm.confirm"
                  type="password"
                  placeholder="再输一次"
                  show-password
                />
              </el-form-item>
              <el-button
                type="primary"
                size="large"
                :loading="submitting"
                class="submit-btn"
                @click="onRegister"
              >
                注 册
              </el-button>
            </el-form>
          </el-tab-pane>
        </el-tabs>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onUnmounted, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { useSiteStore } from '@/stores/site'
import { sendEmailCode, loginByEmailCode } from '@/api/auth'
import { validatePassword } from '@/utils/format'
import { User, Lock, Message, Key, EditPen, Connection, Star } from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const siteStore = useSiteStore()

const tab = ref('login')
const loginMode = ref('password') // 'password' | 'email'
const submitting = ref(false)

// 是否开放注册（由站点配置 site.allow_register 控制，默认开启）
const allowRegister = computed(
  () => siteStore.getConfig('site.allow_register', '1') === '1'
)
const sendingCode = ref(false)
const passwordHint = ref('')

// 登录冷却计时器
const emailLoginCooldown = ref(0)
const registerCooldown = ref(0)
let cooldownTimer = null

// 密码登录表单
const loginForm = reactive({ username: '', password: '' })
const loginFormRef = ref()
const loginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

// 箱验证码登录表单
const emailLoginForm = reactive({ email: '', code: '' })
const emailLoginFormRef = ref()
const emailLoginRules = {
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ],
  code: [
    { required: true, message: '请输入验证码', trigger: 'blur' },
    { len: 6, message: '验证码为6位', trigger: 'blur' }
  ]
}

// 注册表单
const registerForm = reactive({
  username: '',
  nickname: '',
  email: '',
  emailCode: '',
  password: '',
  confirm: ''
})
const registerFormRef = ref()
const registerRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '长度 3-20 字符', trigger: 'blur' }
  ],
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ],
  emailCode: [
    { required: true, message: '请输入验证码', trigger: 'blur' },
    { len: 6, message: '验证码为6位', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    {
      validator: (rule, value, cb) => {
        const result = validatePassword(value)
        if (!result.valid) return cb(new Error(result.message))
        cb()
      },
      trigger: 'blur'
    }
  ],
  confirm: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (rule, value, cb) => {
        if (value !== registerForm.password) return cb(new Error('两次密码不一致'))
        cb()
      },
      trigger: 'blur'
    }
  ]
}

// 密码输入实时校验提示
function onPasswordInput() {
  if (!registerForm.password) {
    passwordHint.value = ''
    return
  }
  const result = validatePassword(registerForm.password)
  passwordHint.value = result.valid ? '' : result.message
}

// 发送验证码通用函数
async function doSendCode(email, type) {
  try {
    await sendEmailCode(email, type)
    ElMessage.success('验证码已发送')
  } catch (e) {
    // error handled in interceptor
  }
}

// 发送登录验证码
async function sendLoginCode() {
  // 先校验邮箱格式
  try {
    await emailLoginFormRef.value.validateField('email')
  } catch (e) {
    return
  }
  sendingCode.value = true
  try {
    await doSendCode(emailLoginForm.email, 'login')
    startCooldown(emailLoginCooldown)
  } finally {
    sendingCode.value = false
  }
}

// 发送注册验证码
async function sendRegisterCode() {
  // 先校验邮箱格式
  try {
    await registerFormRef.value.validateField('email')
  } catch (e) {
    return
  }
  sendingCode.value = true
  try {
    await doSendCode(registerForm.email, 'register')
    startCooldown(registerCooldown)
  } finally {
    sendingCode.value = false
  }
}

// 启动冷却计时
function startCooldown(cooldownRef) {
  cooldownRef.value = 60
  if (!cooldownTimer) {
    cooldownTimer = setInterval(() => {
      if (emailLoginCooldown.value > 0) emailLoginCooldown.value--
      if (registerCooldown.value > 0) registerCooldown.value--
      if (emailLoginCooldown.value === 0 && registerCooldown.value === 0) {
        clearInterval(cooldownTimer)
        cooldownTimer = null
      }
    }, 1000)
  }
}

// 密码登录
async function onPasswordLogin() {
  if (!loginFormRef.value) return
  try {
    await loginFormRef.value.validate()
  } catch (e) {
    return
  }
  submitting.value = true
  try {
    await userStore.login({
      username: loginForm.username,
      password: loginForm.password
    })
    ElMessage.success('登录成功')
    const redirect = route.query.redirect || '/'
    router.replace(redirect)
  } catch (e) {
    // error handled in interceptor
  } finally {
    submitting.value = false
  }
}

// 邮箱验证码登录
async function onEmailLogin() {
  if (!emailLoginFormRef.value) return
  try {
    await emailLoginFormRef.value.validate()
  } catch (e) {
    return
  }
  submitting.value = true
  try {
    await loginByEmailCode({
      email: emailLoginForm.email,
      code: emailLoginForm.code
    })
    // 登录成功后刷新用户信息
    await userStore.refreshProfile()
    ElMessage.success('登录成功')
    const redirect = route.query.redirect || '/'
    router.replace(redirect)
  } catch (e) {
    // error handled in interceptor
  } finally {
    submitting.value = false
  }
}

// 注册
async function onRegister() {
  if (!registerFormRef.value) return
  try {
    await registerFormRef.value.validate()
  } catch (e) {
    return
  }
  submitting.value = true
  try {
    await userStore.register({
      username: registerForm.username,
      password: registerForm.password,
      nickname: registerForm.nickname,
      email: registerForm.email,
      emailCode: registerForm.emailCode
    })
    ElMessage.success('注册成功，请登录')
    tab.value = 'login'
    loginForm.username = registerForm.username
    loginForm.password = ''
  } catch (e) {
    // error handled in interceptor
  } finally {
    submitting.value = false
  }
}

// 确保站点配置已加载（用于注册开关判断）
onMounted(() => {
  if (!siteStore.loaded) {
    siteStore.fetchSiteConfig().catch(() => {})
  }
})

// 清理计时器
onUnmounted(() => {
  if (cooldownTimer) {
    clearInterval(cooldownTimer)
    cooldownTimer = null
  }
})
</script>

<style lang="scss" scoped>
.login-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #1a1a2e 0%, #2d2d44 50%, #4a3a4a 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  position: relative;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    top: -100px;
    right: -100px;
    width: 400px;
    height: 400px;
    background: radial-gradient(circle, rgba(232, 195, 158, 0.15) 0%, transparent 60%);
  }
  &::after {
    content: '';
    position: absolute;
    bottom: -100px;
    left: -100px;
    width: 400px;
    height: 400px;
    background: radial-gradient(circle, rgba(196, 69, 54, 0.15) 0%, transparent 60%);
  }
}

.login-container {
  display: grid;
  grid-template-columns: 1fr 1.1fr;
  width: 100%;
  max-width: 880px;
  background: #fff;
  border-radius: var(--radius-xl);
  overflow: hidden;
  box-shadow: var(--shadow-xl);
  position: relative;
  z-index: 1;
}

.brand-side {
  background: linear-gradient(160deg, #1a1a2e 0%, #2d2d44 100%);
  color: #fff;
  padding: 60px 50px;
  display: flex;
  align-items: center;
  position: relative;
}

.brand-inner {
  position: relative;
  z-index: 1;
}

.brand-name {
  font-family: var(--font-serif);
  font-size: 32px;
  font-weight: 700;
  letter-spacing: 4px;
  margin-bottom: 8px;
  margin-top: 4px;
}

.brand-tag {
  font-size: 14px;
  color: var(--color-accent);
  letter-spacing: 4px;
  margin-bottom: 40px;
}

.brand-points {
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 14px;
  li {
    display: flex;
    align-items: center;
    gap: 10px;
    font-size: 14px;
    color: rgba(255, 255, 255, 0.8);
    .el-icon {
      color: var(--color-accent);
      font-size: 16px;
    }
  }
}

.form-side {
  padding: 48px 50px;
  display: flex;
  flex-direction: column;
}

.login-tabs {
  flex: 1;
  :deep(.el-tabs__nav-wrap)::after {
    background: var(--color-border-light);
  }
  :deep(.el-tabs__item) {
    font-size: 16px;
    font-weight: 500;
    height: 48px;
    line-height: 48px;
    &.is-active {
      color: var(--color-primary);
    }
  }
  :deep(.el-tabs__active-bar) {
    background: var(--color-primary);
  }
}

.login-mode-switch {
  margin-bottom: 20px;
  text-align: center;
}

.code-input-row {
  display: flex;
  gap: 12px;
  .el-input {
    flex: 1;
  }
  .send-code-btn {
    width: 120px;
  }
}

.password-hint {
  font-size: 12px;
  color: var(--color-danger);
  margin-top: 4px;
  line-height: 1.4;
}

.submit-btn {
  width: 100%;
  height: 44px;
  font-size: 15px;
  letter-spacing: 4px;
  margin-top: 8px;
  border-radius: 22px;
}

@media (max-width: 720px) {
  .login-container {
    grid-template-columns: 1fr;
  }
  .brand-side {
    padding: 40px 30px;
  }
  .form-side {
    padding: 32px 24px;
  }
  .code-input-row {
    flex-direction: column;
    .send-code-btn {
      width: 100%;
    }
  }
}
</style>