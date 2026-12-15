<template><view class="row between line-row" :class="{checked:modelValue}" ><button class="row flex-1 check" :aria-pressed="!!modelValue" @click="$emit('update:modelValue',!modelValue)"><text class="check-box">{{modelValue ? '✓' : ''}}</text><view class="flex-1"><text class="stock-title">{{title}}</text><text v-if="description" class="subtle">{{description}}</text></view></button><slot /></view></template>
<script setup>
defineProps({modelValue:Boolean,title:String,description:String})
defineEmits(['update:modelValue'])
</script>
<style scoped>.check{min-height:42px;text-align:left}.check-box{width:19px;height:19px;display:flex;align-items:center;justify-content:center;border-radius:5px;border:1px solid #5b7998;color:#b9d9ff;flex-shrink:0}.checked .check-box{background:#254c7a;border-color:#8cbcff}.stock-title{display:block;font-weight:650}</style>
