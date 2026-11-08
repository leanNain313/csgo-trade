<template>
  <div class="login-page" ref="pageRef">
    <section class="brand-panel">
      <router-link class="brand-mark" to="/">
        <span class="mark">CS</span>
        <span>饰品交易与资产管理</span>
      </router-link>
      <div class="brand-copy">
        <p class="brand-kicker">CS:GO 饰品智能分析</p>
        <h1>让每一件饰品，都拥有智能决策的价值</h1>
        <p class="brand-subtitle">登录后记录购入、持仓和流水，并查看 SteamDT 与 CSQAQ 行情。多智能体分析仍在规划，不会自动交易。</p>
        <ul class="brand-points">
          <li>购入、库存与交易流水放在同一套记录里</li>
          <li>大盘快照、成交额和 K 线集中查看</li>
          <li>首页中的 AI 决策是规划示意，不是实时建议</li>
        </ul>
      </div>
    </section>
    <section class="auth-panel">
      <div class="card-head">
        <p class="card-kicker">账号</p>
        <h2>{{ activeTabTitle }}</h2>
      </div>
      <a-tabs v-model:activeKey="activeTab" class="auth-tabs">
        <a-tab-pane key="login" tab="登录">
          <a-form :model="loginForm" layout="vertical" @finish="handleLogin">
            <a-form-item label="用户名" name="username" :rules="[{ required: true, message: '请输入用户名' }]">
              <a-input v-model:value="loginForm.username" size="large" placeholder="请输入用户名" autocomplete="username">
                <template #prefix><UserOutlined /></template>
              </a-input>
            </a-form-item>
            <a-form-item label="密码" name="password" :rules="[{ required: true, message: '请输入密码' }]">
              <a-input-password
                v-model:value="loginForm.password"
                size="large"
                placeholder="请输入密码"
                autocomplete="current-password"
              >
                <template #prefix><LockOutlined /></template>
              </a-input-password>
            </a-form-item>
            <a-button type="primary" html-type="submit" block size="large" class="submit-btn" :loading="loading">
              登录
            </a-button>
            <div class="login-links">
              <a @click="setTab('register')">注册账号</a>
              <a @click="setTab('forgot')">忘记密码</a>
            </div>
          </a-form>
        </a-tab-pane>
        <a-tab-pane key="register" tab="注册">
          <a-form :model="registerForm" layout="vertical" @finish="handleRegister">
            <a-form-item label="用户名" name="username" :rules="[{ required: true, message: '请输入用户名' }]">
              <a-input v-model:value="registerForm.username" size="large" placeholder="设置用户名" autocomplete="username">
                <template #prefix><UserOutlined /></template>
              </a-input>
            </a-form-item>
            <a-form-item label="邮箱" name="email" :rules="[{ required: true, type: 'email', message: '请输入有效邮箱' }]">
              <a-input v-model:value="registerForm.email" size="large" placeholder="name@example.com" autocomplete="email">
                <template #prefix><MailOutlined /></template>
              </a-input>
            </a-form-item>
            <a-form-item label="验证码" name="verificationCode" :rules="[{ required: true, message: '请输入验证码' }]">
              <a-input-group compact class="code-group">
                <a-input
                  v-model:value="registerForm.verificationCode"
                  size="large"
                  placeholder="邮箱验证码"
                  autocomplete="one-time-code"
                >
                  <template #prefix><SafetyCertificateOutlined /></template>
                </a-input>
                <a-button size="large" class="code-btn" :disabled="registerCountdown > 0" @click="sendRegisterCode">
                  {{ registerCountdown > 0 ? `${registerCountdown}s` : '获取验证码' }}
                </a-button>
              </a-input-group>
            </a-form-item>
            <a-form-item label="密码" name="password" :rules="[{ required: true, message: '请输入密码' }]">
              <a-input-password
                v-model:value="registerForm.password"
                size="large"
                placeholder="设置登录密码"
                autocomplete="new-password"
              >
                <template #prefix><LockOutlined /></template>
              </a-input-password>
            </a-form-item>
            <a-button type="primary" html-type="submit" block size="large" class="submit-btn" :loading="loading">
              注册
            </a-button>
          </a-form>
        </a-tab-pane>
        <a-tab-pane key="forgot" tab="找回密码">
          <a-form :model="resetForm" layout="vertical" @finish="handleResetPassword">
            <a-form-item label="注册邮箱" name="email" :rules="[{ required: true, type: 'email', message: '请输入有效邮箱' }]">
              <a-input v-model:value="resetForm.email" size="large" placeholder="注册邮箱" autocomplete="email">
                <template #prefix><MailOutlined /></template>
              </a-input>
            </a-form-item>
            <a-form-item label="验证码" name="verificationCode" :rules="[{ required: true, message: '请输入验证码' }]">
              <a-input-group compact class="code-group">
                <a-input
                  v-model:value="resetForm.verificationCode"
                  size="large"
                  placeholder="邮箱验证码"
                  autocomplete="one-time-code"
                >
                  <template #prefix><SafetyCertificateOutlined /></template>
                </a-input>
                <a-button size="large" class="code-btn" :disabled="resetCountdown > 0" @click="sendResetCode">
                  {{ resetCountdown > 0 ? `${resetCountdown}s` : '获取验证码' }}
                </a-button>
              </a-input-group>
            </a-form-item>
            <a-form-item label="新密码" name="newPassword" :rules="[{ required: true, message: '请输入新密码' }]">
              <a-input-password
                v-model:value="resetForm.newPassword"
                size="large"
                placeholder="设置新密码"
                autocomplete="new-password"
              >
                <template #prefix><LockOutlined /></template>
              </a-input-password>
            </a-form-item>
            <a-button type="primary" html-type="submit" block size="large" class="submit-btn" :loading="loading">
              重置密码
            </a-button>
          </a-form>
        </a-tab-pane>
      </a-tabs>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { LockOutlined, MailOutlined, SafetyCertificateOutlined, UserOutlined } from '@ant-design/icons-vue'
import gsap from 'gsap'
import { login, register, resetPassword, sendVerificationCode } from '@/api/user'
import { setToken, setUser } from '@/utils/auth'

const router = useRouter()
const route = useRoute()
const loading = ref(false)
const activeTab = ref('login')
const registerCountdown = ref(0)
const resetCountdown = ref(0)
const pageRef = ref<HTMLElement | null>(null)
const timers: number[] = []
const loginForm = reactive({ username: '', password: '' })
const registerForm = reactive({ username: '', password: '', email: '', verificationCode: '' })
const resetForm = reactive({ email: '', verificationCode: '', newPassword: '' })
const activeTabTitle = computed(() => {
  if (activeTab.value === 'register') return '创建账号'
  if (activeTab.value === 'forgot') return '重置密码'
  return '账号登录'
})
const applyTabFromRoute = () => {
  const tab = typeof route.query.tab === 'string' ? route.query.tab : ''
  if (tab === 'register' || tab === 'forgot' || tab === 'login') {
    activeTab.value = tab
  }
}
const setTab = (tab: string) => {
  activeTab.value = tab
  router.replace({ path: '/login', query: tab === 'login' ? undefined : { tab } })
}
const getPostAuthPath = () => {
  const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
  if (redirect && redirect !== '/' && !redirect.startsWith('/login')) {
    return redirect
  }
  return '/statistics'
}
watch(
  () => route.query.tab,
  () => applyTabFromRoute(),
  { immediate: true }
)
watch(activeTab, (tab) => {
  if (route.path !== '/login') return
  const routeTab = typeof route.query.tab === 'string' ? route.query.tab : ''
  if (routeTab !== tab) {
    router.replace({ path: '/login', query: tab === 'login' ? undefined : { tab } })
  }
})
const startCountdown = (target: typeof registerCountdown) => {
  target.value = 60
  const timer = window.setInterval(() => {
    target.value -= 1
    if (target.value <= 0) window.clearInterval(timer)
  }, 1000)
  timers.push(timer)
}
const sendRegisterCode = async () => {
  if (!registerForm.email) {
    message.warning('请先填写邮箱')
    return
  }
  await sendVerificationCode(registerForm.email, 'REGISTER')
  message.success('验证码已发送')
  startCountdown(registerCountdown)
}
const sendResetCode = async () => {
  if (!resetForm.email) {
    message.warning('请先填写邮箱')
    return
  }
  await sendVerificationCode(resetForm.email, 'RESET_PASSWORD')
  message.success('验证码已发送')
  startCountdown(resetCountdown)
}
const handleLogin = async () => {
  loading.value = true
  try {
    const user = await login(loginForm)
    setToken(user.token)
    setUser(user)
    if (user.loginInfo) {
      sessionStorage.setItem('loginInfo', JSON.stringify({
        ip: user.loginInfo.ip,
        location: user.loginInfo.location,
        country: user.loginInfo.country,
        region: user.loginInfo.region,
        city: user.loginInfo.city,
        isp: user.loginInfo.isp,
        loginTime: new Date().toISOString()
      }))
    }
    router.push(getPostAuthPath())
  } finally {
    loading.value = false
  }
}
const handleRegister = async () => {
  loading.value = true
  try {
    const user = await register(registerForm)
    setToken(user.token)
    setUser(user)
    message.success('注册成功')
    router.push('/statistics')
  } finally {
    loading.value = false
  }
}
const handleResetPassword = async () => {
  loading.value = true
  try {
    await resetPassword(resetForm)
    message.success('密码重置成功，请登录')
    setTab('login')
  } finally {
    loading.value = false
  }
}
let ctx: gsap.Context | null = null
onMounted(() => {
  document.documentElement.classList.add('login-root')
  const root = pageRef.value
  if (!root || window.matchMedia('(prefers-reduced-motion: reduce)').matches) return
  ctx = gsap.context(() => {
    gsap.from('.brand-mark', { y: 16, opacity: 0, duration: 0.7, ease: 'power3.out' })
    gsap.from('.brand-copy', { y: 22, opacity: 0, duration: 0.8, delay: 0.08, ease: 'power3.out' })
    gsap.from('.auth-panel', { y: 22, opacity: 0, duration: 0.8, delay: 0.14, ease: 'power3.out' })
  }, root)
})
onBeforeUnmount(() => {
  timers.forEach((timer) => window.clearInterval(timer))
  ctx?.revert()
  document.documentElement.classList.remove('login-root')
})
</script>

<style scoped>
.login-page {
  --ink: #e8eef7;
  --body: #d5deea;
  --muted: #9aa8bd;
  --ice: #8ec9f5;
  --line: rgba(173, 208, 255, 0.16);
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(280px, 520px) minmax(320px, 440px);
  align-items: center;
  justify-content: center;
  gap: 72px;
  padding: 48px;
  color: var(--ink);
  color-scheme: dark;
  font-family: "PingFang SC", "Hiragino Sans GB", "Microsoft YaHei", "Noto Sans SC", sans-serif;
  background-color: #070b14;
  background-image:
    linear-gradient(90deg, rgba(7, 11, 20, 0.35) 0%, rgba(7, 11, 20, 0.78) 46%, rgba(7, 11, 20, 0.94) 100%),
    url('/images/landing/hero-ambience.webp');
  background-position: center, left center;
  background-size: cover;
  background-repeat: no-repeat;
}
.brand-mark {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  color: var(--ink);
  font-size: 15px;
  font-weight: 600;
  text-decoration: none;
}
.mark {
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  border: 1px solid rgba(142, 201, 245, 0.55);
  color: var(--ice);
  font-size: 13px;
  letter-spacing: 0.04em;
}
.brand-copy {
  margin-top: 48px;
}
.brand-kicker,
.card-kicker {
  margin-bottom: 14px;
  color: var(--ice);
  font-size: 14px;
  letter-spacing: 0.14em;
}
.brand-copy h1 {
  max-width: 11em;
  font-size: clamp(36px, 4vw, 52px);
  font-weight: 600;
  line-height: 1.18;
  letter-spacing: -0.03em;
}
.brand-subtitle {
  max-width: 34em;
  margin-top: 18px;
  color: var(--body);
  font-size: 17px;
  line-height: 1.75;
}
.brand-points {
  margin: 28px 0 0;
  padding: 0;
  list-style: none;
  color: var(--muted);
  font-size: 15px;
}
.brand-points li {
  position: relative;
  padding-left: 16px;
  line-height: 1.7;
}
.brand-points li + li {
  margin-top: 8px;
}
.brand-points li::before {
  content: "";
  position: absolute;
  top: 0.55em;
  left: 0;
  width: 6px;
  height: 6px;
  background: var(--ice);
}
.auth-panel {
  padding: 28px 28px 20px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: rgba(16, 24, 38, 0.92);
}
.card-head h2 {
  font-size: 28px;
  font-weight: 600;
  line-height: 1.25;
}
.auth-tabs {
  margin-top: 18px;
}
.submit-btn {
  height: 48px;
  border-color: #8ec9f5;
  background: #8ec9f5;
  color: #071018;
  font-weight: 600;
}
.submit-btn:hover {
  border-color: #d7efff;
  background: #d7efff;
  color: #071018;
}
.login-links {
  display: flex;
  justify-content: space-between;
  margin-top: 16px;
}
.login-links a {
  color: var(--ice);
  font-size: 15px;
  cursor: pointer;
}
.login-links a:hover {
  text-decoration: underline;
}
.code-group {
  display: flex;
}
.code-group :deep(.ant-input-affix-wrapper) {
  flex: 1;
  width: auto;
}
.code-btn {
  width: 118px;
  flex: 0 0 118px;
}
.auth-panel :deep(.ant-input-affix-wrapper:has(input:-webkit-autofill)),
.auth-panel :deep(.ant-input-affix-wrapper:has(input:-webkit-autofill):hover),
.auth-panel :deep(.ant-input-affix-wrapper:focus-within:has(input:-webkit-autofill)) {
  background: #0c1320;
  background-color: #0c1320;
}
.auth-panel :deep(input:-webkit-autofill),
.auth-panel :deep(input:-webkit-autofill:hover),
.auth-panel :deep(input:-webkit-autofill:focus),
.auth-panel :deep(input:-webkit-autofill:active),
.auth-panel :deep(input:autofill) {
  -webkit-text-fill-color: #e8eef7 !important;
  caret-color: #e8eef7;
  color: #e8eef7 !important;
  background-color: #0c1320 !important;
  box-shadow: 0 0 0 1000px #0c1320 inset !important;
  -webkit-box-shadow: 0 0 0 1000px #0c1320 inset !important;
  transition: background-color 99999s ease-out 0s;
}
@media (max-width: 900px) {
  .login-page {
    grid-template-columns: minmax(0, 480px);
    gap: 28px;
    padding: 28px 20px 40px;
    background-image:
      linear-gradient(180deg, rgba(7, 11, 20, 0.72), rgba(7, 11, 20, 0.94)),
      url('/images/landing/hero-ambience.webp');
  }
  .brand-copy {
    margin-top: 28px;
  }
  .brand-points {
    display: none;
  }
}
@media (max-width: 560px) {
  .login-page {
    padding: 20px 14px 32px;
  }
  .auth-panel {
    padding: 22px 16px 16px;
  }
  .code-btn {
    width: 104px;
    flex-basis: 104px;
    padding-inline: 8px;
  }
}
</style>

<style>
html.login-root,
html.login-root body,
html.login-root #app {
  background: #070b14;
  color-scheme: dark;
}
</style>
