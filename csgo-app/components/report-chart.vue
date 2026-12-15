<template><view class="panel panel-pad stack"><view class="row between"><text class="section-title">{{title}}</text><text class="quiet">CNY</text></view>
 <text v-if="!values.length" class="subtle">此范围暂无数据</text>
 <template v-else><view class="plot" :class="{grouped}" role="group" :aria-label="title"><view class="axis"/><view v-for="(segment,i) in segments" :key="i" class="column" :class="{marked:segment.includes(active)}" @click="select(segment)"><view class="bar" :class="Number(segment[0].value)<0 ? 'negative':'positive'" :style="{height:`${Math.max(1,Math.abs(Number(segment[0].value))/ceiling*46)}%`}" /></view></view>
 <view class="row between"><text class="quiet">{{label(values[0])}}</text><text class="quiet">{{label(last(values))}}</text></view>
 <choice-field v-if="selectedGroup.length>1" v-model="selectedIndex" :options="groupOptions" label="查看区间内数据" />
 <view v-if="active" class="row between"><text>{{label(active)}}</text><text class="num" :class="tone(active.value)">{{yuan(active.value,true)}}</text></view></template>
</view></template>
<script setup>
import {computed,ref,watch} from 'vue'
import ChoiceField from './choice-field.vue'
import {last,yuan,tone} from '../lib/domain.mjs'
const p=defineProps({title:String,values:{type:Array,default:()=>[]},grouped:Boolean})
const selectedGroup=ref([]),selectedIndex=ref(0)
watch(()=>p.values,()=>{selectedGroup.value=[];selectedIndex.value=0})
const label=x=>x?.date || x?.name || '—'
const ceiling=computed(()=>p.values.reduce((max,x)=>Math.max(max,Math.abs(Number(x.value) || 0)),1))
const segments=computed(()=>{const size=Math.max(1,Math.ceil(p.values.length/45));const result=[];for(let i=0;i<p.values.length;i+=size){const group=p.values.slice(i,i+size);const peak=group.reduce((a,b)=>Math.abs(Number(b.value))>Math.abs(Number(a.value)) ? b:a);result.push([peak,...group.filter(x=>x!==peak)])}return result})
const active=computed(()=>selectedGroup.value[selectedIndex.value])
const groupOptions=computed(()=>selectedGroup.value.map((x,i)=>({label:`${label(x)} · ${yuan(x.value,true)}`,value:i})))
function select(segment){selectedGroup.value=segment;selectedIndex.value=0}
</script>
<style scoped>.plot{display:flex;height:132px;position:relative;gap:1px;border-top:1px solid var(--line);border-bottom:1px solid var(--line)}.plot.grouped{height:94px}.axis{position:absolute;left:0;right:0;top:50%;height:1px;background:#456177}.column{position:relative;flex:1;min-width:0}.column.marked{background:rgba(108,151,204,.18)}.bar{position:absolute;left:15%;width:70%;border-radius:3px 3px 0 0}.positive{bottom:50%;background:#80b6f7}.negative{top:50%;background:#64dbc0;border-radius:0 0 3px 3px}</style>
