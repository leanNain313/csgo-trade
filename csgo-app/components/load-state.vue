<template>
  <view v-if="error" class="panel panel-pad stack" role="alert"><text>{{error}}</text><button class="btn btn-secondary" @click="$emit('retry')">重试</button></view>
  <view v-else-if="loading" class="panel panel-pad subtle" aria-live="polite">正在加载…</view>
  <empty-state v-else-if="empty" :title="empty" :message="message" />
</template>
<script setup>
import EmptyState from './empty-state.vue'
defineProps({error:String,loading:Boolean,empty:String,message:String})
defineEmits(['retry'])
</script>
