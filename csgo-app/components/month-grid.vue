<template><view class="panel panel-pad"><view class="row between"><button class="ghost" aria-label="上个月" @click="$emit('shift',-1)">‹ 上月</button><text class="num month">{{year}} 年 {{month}} 月</text><button class="ghost" aria-label="下个月" @click="$emit('shift',1)">下月 ›</button></view>
<view class="month-grid"><text v-for="d in ['一','二','三','四','五','六','日']" :key="d" class="quiet weekday">{{d}}</text><view v-for="n in offset" :key="`pad${n}`" /><button v-for="d in days" :key="d" class="day" :class="[classes(d),{selected:day(d)===selected}]" :aria-label="day(d)" @click="$emit('pick',day(d))">{{d}}</button></view><slot /></view></template>
<script setup>
import { computed } from 'vue'
import { pad } from '../lib/domain.mjs'
const p=defineProps({year:Number,month:Number,selected:String,values:Object})
defineEmits(['shift','pick'])
const offset=computed(() => (new Date(p.year,p.month-1,1).getDay()+6)%7)
const days=computed(() => new Date(p.year,p.month,0).getDate())
const day=d => `${p.year}-${pad(p.month)}-${pad(d)}`
const classes=d => {const value=p.values?.[day(d)]; return value == null ? '' : Number(value.value)>0 ? 'calendar-up' : Number(value.value)<0 ? 'calendar-down' : 'calendar-zero'}
</script>
<style scoped>.month-grid { display:grid; grid-template-columns:repeat(7,minmax(0,1fr)); gap:3px; }.weekday{text-align:center}.month{font-weight:700}.day { margin:0; width:100%; min-height:35px; border-radius:5px; border:1px solid transparent; background:#1b2b3b; color:#c7d9ea; font-size:12px; }.day.selected{border-color:#93bffe}.day.calendar-up{background:#542f40;color:#ffc3cb}.day.calendar-down{background:#164237;color:#a4f2d9}.day.calendar-zero{background:#304965;color:#ecf3ff}</style>
