<template>
  <view class="segments" role="group" :aria-label="label">
    <button v-for="option in options" :key="option.value" class="segment" :class="{ active: modelValue === option.value }" :aria-pressed="modelValue === option.value" hover-class="pressed" @click="$emit('update:modelValue',option.value)">{{ option.label }}</button>
  </view>
</template>
<script setup>
defineProps({ options: { type: Array, required: true }, modelValue: [String, Number], label: String })
defineEmits(['update:modelValue'])
</script>
<style scoped>
.segments { display:flex; gap:4px; border:1px solid #424b56; background:#191e26; border-radius:10px; padding:3px; }
.segment { flex:1; min-width:0; min-height:37px; padding:3px 5px; color:#b2bdc9; border:1px solid transparent; border-radius:7px; font-size:13px; }
.segment.active { color:#a4edf2; font-weight:650; border-color:#5b9da8; background:#283b46; }
</style>
