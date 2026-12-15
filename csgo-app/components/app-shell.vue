<template>
  <view class="shell" :class="{ 'has-tabs': tabPage, 'public-shell': publicPage }">
    <view class="safe-top" />
    <view v-if="!hideHeader" class="top-bar" :class="{ secondary: fallback }">
      <button v-if="fallback" class="back-button" aria-label="返回" hover-class="pressed" @click="back(fallback)"><ui-icon name="back" :size="22" /></button>
      <view class="flex-1">
        <text v-if="eyebrow" class="kicker top-kicker">{{ eyebrow }}</text>
        <text class="top-title ellipsis" role="heading" aria-level="1">{{ title }}</text>
      </view>
      <slot name="action"></slot>
    </view>
    <view class="content" :class="{ 'detail-content': !tabPage }"><template v-if="publicPage || user"><slot /></template><view v-else-if="authIssue" class="panel panel-pad stack"><text>{{ authIssue }}</text><button class="btn btn-secondary" @click="ensureSession()">重试</button><button class="btn btn-secondary" @click="signOut">返回登录</button></view><text v-else class="subtle">正在检查登录状态…</text></view>
    <glass-dock v-if="tabPage && user" :current="tabName" />
  </view>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { authIssue, clearSession, currentPage, requireLogin, user } from '../lib/session.js'
import { ensureSession } from '../lib/request.js'
import { back } from '../lib/nav.js'
import UiIcon from './ui-icon.vue'
import GlassDock from './glass-dock.vue'
const props = defineProps({ title:String, eyebrow:String, fallback:String, tabPage:Boolean, publicPage:Boolean, hideHeader:Boolean })
const tabName = ref('')
function syncDock() {
  if (!props.tabPage) return
  tabName.value = currentPage()?.route?.split('/')[1]
  uni.hideTabBar({ animation:false })
}
onShow(syncDock)
onMounted(() => { syncDock(); if (!props.publicPage) ensureSession() })
function signOut() { clearSession(); requireLogin({resume:false}) }
</script>
<style scoped>
.safe-top { height:var(--status-bar-height,0px); }
.top-bar { display:flex; align-items:center; gap:9px; max-width:630px; margin:0 auto; padding:16px 18px 11px; }
.top-kicker { display:block; margin-bottom:4px; }
.top-title { font-size:26px; line-height:1.22; font-weight:750; letter-spacing:-.035em; }
.secondary { min-height:55px; padding-top:6px; padding-bottom:4px; }
.secondary .top-title { font-size:19px; }
.back-button { width:44px; height:44px; margin-left:-10px; display:flex; align-items:center; justify-content:center; flex-shrink:0; }
@media (max-width:350px) { .top-bar { padding-left:12px; padding-right:12px; } }
</style>
