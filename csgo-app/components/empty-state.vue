<template>
  <view class="empty panel">
    <view class="empty-icon"><ui-icon :name="icon" :size="24" /></view>
    <text class="empty-title">{{ title }}</text>
    <text v-if="message" class="subtle">{{ message }}</text>
    <slot />
  </view>
</template>
<script setup>
import UiIcon from './ui-icon.vue'
defineProps({ title: String, message: String, icon: { type: String, default: 'inventory' } })
</script>
<style scoped>
.empty { display:flex; flex-direction:column; align-items:center; gap:7px; padding:25px 15px; text-align:center; }
.empty-title { font-size:15px; font-weight:650; }
.empty-icon { display:flex; justify-content:center; align-items:center; width:44px; height:44px; border-radius:10px; background:#23374c; }
</style>
