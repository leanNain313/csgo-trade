<template>
  <bottom-sheet :open="open" :title="title" @close="$emit('close')">
    <text>{{message}}</text>
    <template #footer><view class="stat-grid"><button class="btn btn-secondary" @click="$emit('close')">取消</button><button class="btn" :class="danger ? 'btn-danger':'btn-primary'" @click="$emit('confirm')">确认</button></view></template>
  </bottom-sheet>
</template>
<script setup>
import BottomSheet from './bottom-sheet.vue'
defineProps({open:Boolean,title:String,message:String,danger:Boolean})
defineEmits(['close','confirm'])
</script>
