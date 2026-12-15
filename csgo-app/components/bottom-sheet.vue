<template>
  <view v-if="open" class="sheet-layer" @touchmove.stop>
    <button class="sheet-scrim" aria-label="关闭弹层" @click="$emit('close')" />
    <view class="sheet" role="dialog" aria-modal="true" :aria-label="title">
      <view class="row between sheet-head"><text class="section-title">{{title}}</text><button class="ghost" @click="$emit('close')">关闭</button></view>
      <scroll-view scroll-y class="sheet-body"><slot /></scroll-view>
      <view v-if="$slots.footer" class="sheet-footer"><slot name="footer" /></view>
    </view>
  </view>
</template>
<script setup>
import { watch, onUnmounted } from 'vue'
import { registerOverlay } from '../lib/overlay.js'
const props=defineProps({open:Boolean,title:String})
const emit=defineEmits(['close'])
let unregister
watch(() => props.open, value => { unregister?.(); unregister=value ? registerOverlay(() => emit('close')) : undefined },{immediate:true})
onUnmounted(() => unregister?.())
</script>
<style scoped>
.sheet-layer { position:fixed; inset:0; z-index:4000; display:flex; align-items:end; justify-content:center; }
.sheet-scrim { position:absolute; inset:0; background:rgba(4,9,16,.73); width:100%; height:100%; }
.sheet { position:relative; width:100%; max-width:600px; border:1px solid #465360; border-radius:18px 18px 0 0; background:#1c2129; box-shadow:0 -14px 50px rgba(0,0,0,.43); padding:0 14px calc(12px + env(safe-area-inset-bottom)); }
.sheet-head { min-height:52px; }
.sheet-body { max-height:55vh; display:block; }
.sheet-footer { padding-top:10px; }
</style>
