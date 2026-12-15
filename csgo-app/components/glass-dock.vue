<template>
  <view class="dock" role="navigation" aria-label="主导航">
    <button v-for="item in items" :key="item.page" class="dock-item" :class="{ active: current === item.page }"
      :aria-current="current === item.page ? 'page' : undefined" @click="current !== item.page && tab(item.page)">
      <ui-icon :name="item.icon + (current === item.page ? '-on' : '')" :size="22" />
      <text>{{ item.label }}</text>
    </button>
  </view>
</template>
<script setup>
import UiIcon from './ui-icon.vue'
import { tab } from '../lib/nav.js'
defineProps({ current: String })
const items = [
  {page:'index',icon:'home',label:'首页'}, {page:'inventory',icon:'inventory',label:'库存'},
  {page:'trades',icon:'trades',label:'交易'}, {page:'watch',icon:'watch',label:'求购'}, {page:'profile',icon:'profile',label:'我的'}
]
</script>
<style scoped>
.dock { position:fixed; z-index:90; left:50%; bottom:10px; bottom:calc(10px + env(safe-area-inset-bottom)); transform:translateX(-50%); width:calc(100% - 30px); max-width:552px; padding:5px; display:flex; align-items:center; border-radius:50px; border:1px solid rgba(185,217,230,.21); background:#1c242c; background-image:linear-gradient(0deg,rgba(67,213,225,.13),transparent 57%); box-shadow:0 8px 32px #080a0dc2,inset 0 1px 0 #ffffff15; }
@supports (backdrop-filter:blur(18px)) { .dock { background-color:rgba(26,32,41,.89); backdrop-filter:blur(18px); } }
.dock-item { display:flex; flex-direction:column; gap:3px; align-items:center; justify-content:center; flex:1; min-width:0; min-height:49px; border-radius:40px; color:#afbbc9; font-size:11px; letter-spacing:.06em; }
.dock-item.active { color:var(--blue); font-weight:700; background:linear-gradient(155deg,#b4d9ea25,#72dcea13); }
.dock-item.active :deep(.glyph) { filter:hue-rotate(333deg) saturate(1.25); }
</style>
