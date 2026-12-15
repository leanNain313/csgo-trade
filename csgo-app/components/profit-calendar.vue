<template><view class="stack"><view class="row between"><text class="section-title">{{unrealized ? '库存浮盈日历' : '已实现盈亏日历'}}</text></view>
 <choice-field v-if="!unrealized" v-model="year" :options="years" label="选择年份"/>
 <load-state :loading="loading" :error="error" @retry="load" />
 <month-grid :year="year" :month="month" :selected="selected" :values="values" @shift="shift" @pick="selected=$event">
 <view v-if="selected" class="cal-detail stack"><view class="row between"><text>{{selected}}</text><text class="num" :class="tone(row?.value)">{{row ? yuan(row.value,true) : (unrealized ? '无采样' : '无卖出盈亏')}}</text></view>
 <template v-if="unrealized && row"><view class="row between subtle"><text>最高 {{yuan(row.maxPnl,true)}}</text><text>最低 {{yuan(row.minPnl,true)}}</text></view><text v-if="row.settled===false" class="quiet">当日未结算</text></template>
 <button v-if="!unrealized" class="btn btn-secondary" @click="go('trade-detail',{date:selected})">查看当日流水</button></view>
 </month-grid><text v-if="unrealized" class="quiet">30 分钟采样 · 0 点结算</text>
</view></template>
<script setup>
import {computed,ref,watch,onMounted} from 'vue'
import {onShow} from '@dcloudio/uni-app'
import MonthGrid from './month-grid.vue'
import ChoiceField from './choice-field.vue'
import LoadState from './load-state.vue'
import {api} from '../lib/api.js'
import {useLoad} from '../lib/load.js'
import {yuan,tone} from '../lib/domain.mjs'
import {go} from '../lib/nav.js'
const p=defineProps({unrealized:Boolean})
const today=new Date(), y=today.getFullYear(),year=ref(y),month=ref(today.getMonth()+1),selected=ref('')
const years=[y-1,y,y+1].map(value=>({label:`${value} 年`,value}))
const {data,loading,error,load}=useLoad(async()=>{const selectedYear=year.value;return {year:selectedYear,rows:await (p.unrealized ? api.unrealized(selectedYear):api.realized(selectedYear))}},{auto:false})
let mounted=false
onMounted(()=>{mounted=true;load()});onShow(()=>{if(mounted)load()})
watch(year,()=>{selected.value='';load()})
const values=computed(()=>Object.fromEntries((data.value?.year===year.value ? data.value.rows || []:[]).map(row=>[row.date,row]))),row=computed(()=>values.value[selected.value])
function shift(dir){const d=new Date(year.value,month.value-1+dir,1);year.value=d.getFullYear();month.value=d.getMonth()+1;selected.value=''}
</script>
<style scoped>.cal-detail{border-top:1px solid var(--line);margin-top:10px;padding-top:10px;gap:7px}</style>
