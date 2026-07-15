<template>
  <div class="password-page">
    <!-- Compact hero header -->
    <section class="password-hero">
      <div class="hero-decor hero-decor-1"></div>
      <div class="hero-decor hero-decor-2"></div>
      <div class="container hero-inner">
        <div class="hero-tag">
          <span class="dot"></span>
          PASSWORD
        </div>
        <h1 class="hero-title">修 改 密 码</h1>
        <p class="hero-subtitle">定期更换密码有助于账号安全</p>
      </div>
    </section>

    <div class="container main-wrap">
      <div class="password-grid">
        <aside class="profile-side fade-in-up">
          <div class="user-card">
            <div class="avatar-wrap">
              <el-avatar :size="84" :src="userStore.avatar || defaultAvatar" />
              <span class="avatar-ring"></span>
            </div>
            <h3 class="user-name">{{ userStore.nickname }}</h3>
            <p class="user-username">@{{ userStore.userInfo?.username }}</p>
            <el-tag v-if="userStore.isAdmin" type="danger" effect="dark" round class="role-tag">
              管理员
            </el-tag>
            <el-tag v-else type="info" effect="plain" round class="role-tag">
              普通用户
            </el-tag>
          </div>
          <nav class="side-nav">
            <router-link
              to="/profile"
              class="nav-link"
              :class="{ active: $route.path === '/profile' }"
            >
              <el-icon><User /></el-icon>
              <span>个人资料</span>
              <el-icon class="link-arrow"><ArrowRight /></el-icon>
            </router-link>
            <router-link
              to="/profile/password"
              class="nav-link"
              :class="{ active: $route.path === '/profile/password' }"
            >
              <el-icon><Lock /></el-icon>
              <span>修改密码</span>
              <el-icon class="link-arrow"><ArrowRight /></el-icon>
            </router-link>
          </nav>
        </aside>

        <main class="password-main fade-in-up" style="animation-delay: 80ms">
          <header class="form-section-head">
            <span class="head-mark">·</span>
            <h3 class="form-section-title">修改密码</h3>
            <span class="head-line"></span>
          </header>
          <el-form
            ref="formRef"
            :model="form"
            :rules="rules"
            label-position="top"
            @keyup.enter="onSubmit"
          >
            <el-form-item label="当前密码" prop="oldPassword">
              <el-input
                v-model="form.oldPassword"
                type="password"
                placeholder="请输入当前密码"
                show-password
                clearable
              >
                <template #prefix><el-icon><Lock /></el-icon></template>
              </el-input>
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input
                v-model="form.newPassword"
                type="password"
                placeholder="至少 6 位"
                show-password
                clearable
              >
                <template #prefix><el-icon><Key /></el-icon></template>
              </el-input>
              <div class="pwd-strength" v-if="form.newPassword">
                <span class="strength-label">强度</span>
                <div class="strength-bar">
                  <div class="bar" :class="strengthClass"></div>
                </div>
                <span class="strength-text" :class="strengthClass">
                  {{ strengthText }}
                </span>
              </div>
            </el-form-item>
            <el-form-item label="确认新密码" prop="confirm">
              <el-input
                v-model="form.confirm"
                type="password"
                placeholder="再输一次"
                show-password
                clearable
              >
                <template #prefix><el-icon><Check /></el-icon></template>
              </el-input>
            </el-form-item>
            <div class="form-actions">
              <el-button type="primary" size="large" :loading="saving" @click="onSubmit" round>
                确认修改
              </el-button>
            </div>
          </el-form>

          <div class="tip-card">
            <h4>
              <el-icon><InfoFilled /></el-icon>
              温馨提示
            </h4>
            <ul>
              <li>密码长度建议 8 位以上，包含字母与数字</li>
              <li>请勿使用与其他网站相同的密码</li>
              <li>修改成功后需要重新登录</li>
            </ul>
          </div>
        </main>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { changePassword } from '@/api/user'
import { utf8ToBase64 } from '@/utils/format'
import { User, Lock, ArrowRight, Key, Check, InfoFilled } from '@element-plus/icons-vue'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const saving = ref(false)

const defaultAvatar =
  'data:image/svg+xml;base64,' +
  utf8ToBase64(
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 80 80"><rect width="80" height="80" rx="40" fill="#e8c39e"/><text x="40" y="52" text-anchor="middle" font-family="serif" font-size="34" font-weight="700" fill="#1a1a2e">李</text></svg>`
  )

const form = reactive({
  oldPassword: '',
  newPassword: '',
  confirm: ''
})

const rules = {
  oldPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '至少 6 位', trigger: 'blur' }
  ],
  confirm: [
    { required: true, message: '请再次输入', trigger: 'blur' },
    {
      validator: (rule, value, cb) => {
        if (value !== form.newPassword) return cb(new Error('两次密码不一致'))
        cb()
      },
      trigger: 'blur'
    }
  ]
}

const strength = computed(() => {
  const pwd = form.newPassword || ''
  if (!pwd) return 0
  let score = 0
  if (pwd.length >= 6) score++
  if (pwd.length >= 10) score++
  if (/[A-Z]/.test(pwd) && /[a-z]/.test(pwd)) score++
  if (/\d/.test(pwd)) score++
  if (/[^A-Za-z0-9]/.test(pwd)) score++
  return Math.min(score, 4)
})

const strengthClass = computed(() => {
  return ['empty', 'weak', 'fair', 'good', 'strong'][strength.value]
})

const strengthText = computed(() => {
  return ['', '弱', '一般', '良好', '强'][strength.value]
})

async function onSubmit() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  saving.value = true
  try {
    await changePassword({
      oldPassword: form.oldPassword,
      newPassword: form.newPassword
    })
    ElMessage.success('修改成功，请重新登录')
    await userStore.logout()
    router.push('/login')
  } catch (e) {
    /* error handled */
  } finally {
    saving.value = false
  }
}
</script>

<style lang="scss" scoped>
.password-page {
  padding-bottom: 24px;
}

// ============================================
// Hero
// ============================================
.password-hero {
  background: linear-gradient(135deg, #1a1a2e 0%, #2d2d44 50%, #4a3a4a 100%);
  color: #fff;
  padding: 56px 0 64px;
  position: relative;
  overflow: hidden;
  margin-bottom: 40px;

  &::before {
    content: '';
    position: absolute;
    inset: 0;
    background-image: var(--paper-noise);
    background-size: 240px;
    opacity: 0.4;
    mix-blend-mode: overlay;
    pointer-events: none;
  }
}

.hero-decor {
  position: absolute;
  pointer-events: none;
}
.hero-decor-1 {
  top: -100px;
  right: -80px;
  width: 320px;
  height: 320px;
  background: radial-gradient(circle, rgba(232, 195, 158, 0.18) 0%, transparent 65%);
  border-radius: 50%;
  filter: blur(2px);
}
.hero-decor-2 {
  bottom: -60px;
  left: 5%;
  width: 200px;
  height: 200px;
  background: radial-gradient(circle, rgba(196, 69, 54, 0.16) 0%, transparent 70%);
  border-radius: 50%;
  filter: blur(4px);
}

.hero-inner {
  position: relative;
  z-index: 1;
  text-align: center;
}

.hero-tag {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-family: var(--font-sans);
  font-size: 11px;
  letter-spacing: 6px;
  color: var(--color-accent);
  margin-bottom: 14px;
  font-weight: 500;

  .dot {
    display: inline-block;
    width: 5px;
    height: 5px;
    background: var(--color-accent);
    border-radius: 50%;
    box-shadow: 0 0 10px var(--color-accent);
  }
}

.hero-title {
  font-family: var(--font-serif);
  font-size: 36px;
  font-weight: 700;
  letter-spacing: 10px;
  margin-bottom: 10px;
  background: linear-gradient(135deg, #fff 0%, #e8c39e 100%);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
  text-indent: 10px;
}

.hero-subtitle {
  font-size: 13.5px;
  color: rgba(255, 255, 255, 0.7);
  letter-spacing: 2px;
}

// ============================================
// Layout
// ============================================
.main-wrap {
  padding: 0 24px;
}

.password-grid {
  display: grid;
  grid-template-columns: 280px 1fr;
  gap: 28px;
  align-items: start;
}

.profile-side {
  background: linear-gradient(180deg, #fff 0%, #fdfaf3 100%);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  padding: 32px 24px;
  position: sticky;
  top: 96px;
  box-shadow: var(--shadow-sm);
  overflow: hidden;
  z-index: 1;

  &::before {
    content: '';
    position: absolute;
    inset: 0;
    background-image: var(--paper-noise);
    background-size: 180px;
    opacity: 0.3;
    pointer-events: none;
    mix-blend-mode: multiply;
  }
}

.user-card {
  text-align: center;
  padding-bottom: 24px;
  border-bottom: 1px dashed var(--color-border-light);
  margin-bottom: 20px;
  position: relative;
  z-index: 1;
}

.avatar-wrap {
  position: relative;
  display: inline-block;
  margin-bottom: 14px;
}

.avatar-ring {
  position: absolute;
  inset: -5px;
  border: 2px solid var(--color-accent);
  border-radius: 50%;
  opacity: 0.4;
  pointer-events: none;
  animation: ringPulse 3s ease-in-out infinite;
}

@keyframes ringPulse {
  0%, 100% { transform: scale(1); opacity: 0.4; }
  50% { transform: scale(1.06); opacity: 0.6; }
}

.user-name {
  font-family: var(--font-serif);
  font-size: 20px;
  font-weight: 600;
  color: var(--color-ink);
  margin-bottom: 4px;
  letter-spacing: 1px;
}

.user-username {
  font-size: 12px;
  color: var(--color-text-muted);
  margin-bottom: 12px;
  letter-spacing: 1px;
}

.role-tag {
  font-family: var(--font-serif);
  letter-spacing: 1px;
}

.side-nav {
  display: flex;
  flex-direction: column;
  gap: 6px;
  position: relative;
  z-index: 1;

  .nav-link {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 11px 14px;
    border-radius: 8px;
    font-size: 14px;
    color: var(--color-text);
    transition: all 0.2s var(--ease);
    position: relative;

    .link-arrow {
      margin-left: auto;
      color: var(--color-text-muted);
      font-size: 14px;
      opacity: 0;
      transform: translateX(-4px);
      transition: all 0.25s var(--ease-out);
    }

    &:hover {
      background: var(--color-bg-alt);
      .link-arrow {
        opacity: 1;
        transform: translateX(0);
      }
    }
    &.active {
      background: rgba(196, 69, 54, 0.08);
      color: var(--color-primary);
      font-weight: 500;
      .link-arrow {
        opacity: 1;
        transform: translateX(0);
        color: var(--color-primary);
      }
      &::before {
        content: '';
        position: absolute;
        left: 0;
        top: 8px;
        bottom: 8px;
        width: 3px;
        background: var(--color-primary);
        border-radius: 0 2px 2px 0;
      }
    }
  }
}

.password-main {
  background: linear-gradient(180deg, #fff 0%, #fdfaf3 100%);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  padding: 36px 40px;
  max-width: 720px;
  box-shadow: var(--shadow-sm);
  position: relative;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    inset: 0;
    background-image: var(--paper-noise);
    background-size: 180px;
    opacity: 0.3;
    pointer-events: none;
    mix-blend-mode: multiply;
  }

  > * {
    position: relative;
    z-index: 1;
  }
}

.form-section-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 24px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--color-border-light);

  .head-mark {
    color: var(--color-primary);
    font-size: 20px;
    line-height: 1;
  }
  .head-line {
    flex: 1;
    height: 1px;
    background: linear-gradient(90deg, var(--color-border), transparent);
  }
}

.form-section-title {
  font-family: var(--font-serif);
  font-size: 18px;
  font-weight: 600;
  color: var(--color-ink);
  letter-spacing: 1px;
}

.pwd-strength {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 8px;
  font-size: 12px;

  .strength-label {
    color: var(--color-text-muted);
    letter-spacing: 1px;
  }
  .strength-bar {
    flex: 1;
    height: 4px;
    background: var(--color-border-light);
    border-radius: 2px;
    overflow: hidden;
    .bar {
      height: 100%;
      width: 0;
      border-radius: 2px;
      transition: all 0.3s var(--ease);
    }
    .bar.weak { width: 25%; background: #d96b5d; }
    .bar.fair { width: 50%; background: var(--color-warning); }
    .bar.good { width: 75%; background: #8aa370; }
    .bar.strong { width: 100%; background: var(--color-success); }
  }
  .strength-text {
    font-weight: 500;
    letter-spacing: 1px;
    &.weak { color: #d96b5d; }
    &.fair { color: var(--color-warning); }
    &.good { color: #8aa370; }
    &.strong { color: var(--color-success); }
  }
}

.form-actions {
  display: flex;
  gap: 12px;
  margin-top: 16px;
}

.tip-card {
  margin-top: 32px;
  padding: 20px 24px;
  background: linear-gradient(180deg, #fff 0%, #fdfaf3 100%);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-md);
  border-left: 3px solid var(--color-accent);
  position: relative;
  z-index: 1;

  h4 {
    display: flex;
    align-items: center;
    gap: 6px;
    font-family: var(--font-serif);
    font-size: 15px;
    color: var(--color-ink);
    margin-bottom: 12px;
    letter-spacing: 1px;
    .el-icon {
      color: var(--color-primary);
      font-size: 16px;
    }
  }
  ul {
    list-style: none;
    display: flex;
    flex-direction: column;
    gap: 8px;
  }
  li {
    font-size: 13px;
    color: var(--color-text-secondary);
    padding-left: 16px;
    position: relative;
    line-height: 1.6;
    &::before {
      content: '·';
      position: absolute;
      left: 6px;
      color: var(--color-primary);
      font-weight: 700;
      font-size: 16px;
      line-height: 1;
      top: 4px;
    }
  }
}

@media (max-width: 960px) {
  .password-grid {
    grid-template-columns: 1fr;
  }
  .profile-side {
    position: static;
  }
  .password-main {
    padding: 28px 24px;
  }
  .hero-title {
    font-size: 28px;
    letter-spacing: 6px;
  }
}
</style>
