<template>
  <button class="field-box select-button" :aria-label="label" @click="open = true"><text class="ellipsis">{{selected?.label || placeholder || label}}</text><ui-icon name="chevron" :size="15" /></button>
  <bottom-sheet :open="open" :title="label" @close="open = false">
    <button v-for="option in options" :key="option.value" class="line-row row between option" :aria-pressed="option.value === modelValue" @click="pick(option.value)"><text>{{option.label}}</text><text v-if="option.value === modelValue" class="ink-blue">✓</text></button>
  </bottom-sheet>
</template>
<script setup>
import { computed, ref } from 'vue'
import BottomSheet from './bottom-sheet.vue'
import UiIcon from './ui-icon.vue'
const p=defineProps({label:String,placeholder:String,options:{type:Array,default:()=>[]},modelValue:[String,Number]})
const emit=defineEmits(['update:modelValue'])
const selected=computed(() => p.options.find(o => o.value === p.modelValue)), open=ref(false)
function pick(value) { open.value=false; emit('update:modelValue',value) }
</script>
<style scoped>.option { min-height:44px; padding:7px 5px; }.select-button { text-align:left; }</style>
