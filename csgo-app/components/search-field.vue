<template>
  <view class="search-box">
    <ui-icon name="search" :size="18" />
    <input :value="modelValue" :placeholder="placeholder" :aria-label="placeholder" placeholder-class="search-placeholder" maxlength="60" confirm-type="search" @input="$emit('update:modelValue',$event.detail.value)" />
    <button v-if="modelValue" class="clear" aria-label="清空搜索" hover-class="pressed" @click="$emit('update:modelValue','')">×</button>
  </view>
</template>
<script setup>
import UiIcon from './ui-icon.vue'
defineProps({ modelValue: String, placeholder: { type: String, default: '搜索饰品名称' } })
defineEmits(['update:modelValue'])
</script>
<style scoped>
.search-box { display:flex; gap:8px; align-items:center; flex:1; min-width:0; min-height:44px; padding:0 12px; border:1px solid var(--line); border-radius:25px; background:#262c35; }
.search-box input { min-width:0; width:0; flex:1; height:42px; font-size:14px; color:#e8f0f8; }
.clear { flex-shrink:0; width:30px; height:38px; font-size:20px; color:#b9cfe6; }
</style>
<style>.search-placeholder { color:#9aaec1; }</style>
