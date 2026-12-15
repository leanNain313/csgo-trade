<template><image :src="`/static/icons/${name}.png`" :style="{ width: `${size}px`, height: `${size}px` }" class="glyph" mode="aspectFit" aria-hidden="true" /></template>
<script setup>
defineProps({ name: { type: String, required: true }, size: { type: Number, default: 18 } })
</script>
<style scoped>.glyph { display:block; flex-shrink:0; }</style>
