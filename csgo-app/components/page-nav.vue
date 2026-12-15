<template><view class="row between page-nav"><button class="btn btn-secondary" :disabled="page<=1" @click="$emit('change',page-1)">上一页</button><text class="quiet num">{{page}} / {{pages}} · {{total}} 条</text><button class="btn btn-secondary" :disabled="page>=pages" @click="$emit('change',page+1)">下一页</button></view></template>
<script setup>
defineProps({page:Number,pages:Number,total:Number})
defineEmits(['change'])
</script>
<style scoped>.page-nav{margin:8px 0}.page-nav .btn{min-height:36px}</style>
