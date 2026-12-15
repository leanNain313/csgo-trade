<template>
  <view class="field">
    <text class="field-label">{{ label }}</text>
    <view class="field-box">
      <input :type="type" :password="secret && !shown" :value="modelValue" :aria-label="label" :maxlength="maxlength" :placeholder="placeholder || label" placeholder-class="field-placeholder" @input="$emit('update:modelValue',$event.detail.value)" />
      <button v-if="secret" class="ghost eye" @click="shown = !shown">{{ shown ? '隐藏' : '显示' }}</button>
      <slot />
    </view>
    <text v-if="error" class="error-text" role="alert">{{ error }}</text>
  </view>
</template>
<script setup>
import { ref } from 'vue'
defineProps({label:String,modelValue:[String,Number],placeholder:String,error:String,type:{type:String,default:'text'},secret:Boolean,maxlength:{type:Number,default:100}})
defineEmits(['update:modelValue'])
const shown=ref(false)
</script>
<style scoped>.eye { flex-shrink:0; padding:0 5px; }.field .error-text { font-size:12px; margin-top:4px; }</style>
<style>.field-placeholder { color:#93a9bf; }</style>
