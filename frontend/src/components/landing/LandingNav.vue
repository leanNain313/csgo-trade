<template>
  <header class="nav" :class="{ 'is-solid': solid || menuOpen }">
    <div class="landing-wrap nav-inner">
      <a class="brand" href="#top" @click="menuOpen = false">
        <span class="mark">CS</span>
        <span class="brand-name">饰品交易与资产管理</span>
      </a>
      <nav class="nav-links" aria-label="页面区块">
        <a
          v-for="item in links"
          :key="item.id"
          class="nav-link"
          :class="{ 'is-active': active === item.id }"
          :href="`#${item.id}`"
          :aria-current="active === item.id ? 'location' : undefined"
        >{{ item.label }}</a>
      </nav>
      <div class="nav-auth">
        <router-link class="nav-login" to="/login">登录</router-link>
        <router-link class="landing-btn landing-btn-primary landing-btn-nav" :to="{ path: '/login', query: { tab: 'register' } }">立即注册</router-link>
      </div>
      <button
        type="button"
        class="nav-toggle"
        :aria-expanded="menuOpen"
        aria-controls="landing-menu"
        :aria-label="menuOpen ? '关闭导航' : '打开导航'"
        @click="menuOpen = !menuOpen"
      >
        <span></span>
        <span></span>
      </button>
    </div>
    <div v-show="menuOpen" id="landing-menu" class="nav-sheet">
      <a
        v-for="item in links"
        :key="item.id"
        :href="`#${item.id}`"
        @click="menuOpen = false"
      >{{ item.label }}</a>
      <button type="button" @click="openLogin">登录</button>
      <router-link class="landing-btn landing-btn-primary" :to="{ path: '/login', query: { tab: 'register' } }" @click="menuOpen = false">立即注册</router-link>
    </div>
  </header>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useLandingEntry } from '@/composables/useLandingEntry'
import { useWindowSize } from '@/hooks/useWindowSize'

const links = [
  { id: 'top', label: '首页' },
  { id: 'capabilities', label: '功能介绍' },
  { id: 'agents', label: 'AI 智能决策' },
  { id: 'market', label: '市场行情' },
  { id: 'help', label: '帮助中心' }
]
const solid = ref(false)
const menuOpen = ref(false)
const active = ref('top')
const { goLogin } = useLandingEntry()
const { width } = useWindowSize()
let observer: IntersectionObserver | null = null
const onScroll = () => {
  solid.value = window.scrollY > 24
}
const onKeydown = (event: KeyboardEvent) => {
  if (event.key === 'Escape') menuOpen.value = false
}
const openLogin = () => {
  menuOpen.value = false
  goLogin()
}
watch(menuOpen, (open) => {
  document.body.style.overflow = open ? 'hidden' : ''
})
watch(width, (value) => {
  if (value > 980) menuOpen.value = false
})
onMounted(() => {
  onScroll()
  window.addEventListener('scroll', onScroll, { passive: true })
  window.addEventListener('keydown', onKeydown)
  const nodes = links.map((item) => document.getElementById(item.id)).filter((node): node is HTMLElement => Boolean(node))
  observer = new IntersectionObserver((entries) => {
    const visible = entries
      .filter((entry) => entry.isIntersecting)
      .sort((a, b) => b.intersectionRatio - a.intersectionRatio)[0]
    if (visible?.target?.id) active.value = visible.target.id
  }, { rootMargin: '-20% 0px -55% 0px', threshold: [0.15, 0.4] })
  nodes.forEach((node) => observer?.observe(node))
})
onBeforeUnmount(() => {
  window.removeEventListener('scroll', onScroll)
  window.removeEventListener('keydown', onKeydown)
  observer?.disconnect()
  document.body.style.overflow = ''
})
</script>

<style scoped>
.nav {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 30;
  height: 72px;
  border-bottom: 1px solid transparent;
  transition: background-color 0.25s ease, border-color 0.25s ease;
}
.nav.is-solid {
  border-bottom-color: rgba(173, 208, 255, 0.12);
}
.nav.is-solid::before {
  content: "";
  position: absolute;
  inset: 0;
  z-index: -1;
  background: rgba(7, 11, 20, 0.78);
  backdrop-filter: blur(16px);
}
.nav-inner {
  height: 72px;
  display: flex;
  align-items: center;
  gap: 20px;
}
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
  color: var(--ink);
  text-decoration: none;
}
.mark {
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  flex: none;
  border: 1px solid rgba(142, 201, 245, 0.55);
  color: var(--ice);
  font-size: 13px;
  letter-spacing: 0.04em;
}
.brand-name {
  font-size: 15px;
  font-weight: 600;
}
.nav-links {
  display: flex;
  gap: 22px;
  margin-left: auto;
}
.nav-link {
  padding: 6px 0;
  border-bottom: 1px solid transparent;
  color: #c5d0e0;
  font-size: 15px;
  text-decoration: none;
  white-space: nowrap;
}
.nav-link:hover,
.nav-link.is-active {
  color: #fff;
  border-bottom-color: var(--ice);
}
.nav-auth {
  display: flex;
  align-items: center;
  gap: 16px;
  flex: none;
}
.nav-login {
  color: var(--body);
  font-size: 15px;
  text-decoration: none;
}
.nav-login:hover {
  color: #fff;
}
.nav-toggle {
  display: none;
  width: 42px;
  height: 42px;
  margin-left: auto;
  border: 1px solid var(--line);
  background: transparent;
  color: var(--ink);
  cursor: pointer;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  gap: 5px;
}
.nav-toggle span {
  display: block;
  width: 16px;
  height: 1px;
  background: currentColor;
}
.nav-sheet {
  position: fixed;
  z-index: 29;
  top: 72px;
  right: 0;
  bottom: 0;
  left: 0;
  padding: 8px 24px 32px;
  overflow: auto;
  background: rgba(7, 11, 20, 0.96);
}
.nav-sheet a,
.nav-sheet button {
  display: block;
  width: 100%;
  padding: 16px 0;
  border: 0;
  border-bottom: 1px solid var(--line);
  background: none;
  color: var(--ink);
  font: inherit;
  font-size: 18px;
  text-align: left;
  text-decoration: none;
  cursor: pointer;
}
.nav-sheet .landing-btn {
  width: 100%;
  margin-top: 18px;
  padding: 0 22px;
  border-bottom: 0;
  color: #071018;
  font-size: 16px;
  text-align: center;
}
@media (max-width: 980px) {
  .nav-links,
  .nav-auth {
    display: none;
  }
  .nav-toggle {
    display: inline-flex;
  }
}
@media (max-width: 380px) {
  .brand-name {
    font-size: 13px;
  }
}
</style>
