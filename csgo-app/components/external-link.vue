<template>
  <!-- #ifdef H5 -->
  <a v-if="safe" class="ghost external" :href="safe" target="_blank" rel="noopener noreferrer">{{label}} ↗</a>
  <!-- #endif -->
  <!-- #ifndef H5 -->
  <button v-if="safe" class="ghost external" @click="open">{{label}} ↗</button>
  <!-- #endif -->
</template>
<script setup>
import { computed } from 'vue'
const p=defineProps({url:String,label:String})
const safe=computed(()=>/^https:\/\/[a-z0-9.-]+(?::\d+)?(?:[/?#]|$)/i.test(p.url || '') ? p.url:'')
function open(){
 // #ifdef APP-PLUS
 plus.runtime.openURL(safe.value)
 // #endif
}
</script>
<style scoped>.external{text-decoration:none;flex-shrink:0;white-space:nowrap}</style>
