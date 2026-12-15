<template><view><view v-if="quote" class="subtle quote"><text>{{dateText(new Date(Number(quote.time)).toISOString().slice(0,16).replace('T',' '))}} UTC</text><text>开 {{yuan(quote.open)}} · 高 {{yuan(quote.high)}} · 低 {{yuan(quote.low)}} · 收 {{yuan(quote.close)}} · 量 {{quote.volume ?? '—'}}</text></view>
 <view class="candles"><view v-for="(point,i) in enriched" :key="point.time" class="candle" :class="[{focused:quote?.time===point.time,cd:flags.cd && cdIndex===i},Number(point.close)>=Number(point.open) ? 'up':'down']" @click="$emit('update:modelValue',Number(point.time))">
  <view class="wick" :style="{top:`${y(point.high)}%`,height:`${Math.max(.4,y(point.low)-y(point.high))}%`}" /><view class="body" :style="{top:`${y(Math.max(point.open,point.close))}%`,height:`${Math.max(.5,Math.abs(y(point.open)-y(point.close)))}%`}" />
  <view v-for="mark in marks(point)" :key="mark.key" class="indicator" :style="{top:`${y(mark.value)}%`,background:mark.color}" />
 </view></view>
 <view class="volume" aria-label="成交量"><view v-for="p in points" :key="p.time" class="vcol"><view :style="{height:`${Math.max(0,Number(p.volume || 0)/maxVolume*100)}%`,background:Number(p.close)>=Number(p.open) ? '#ad6674':'#4db4a0'}" /></view></view>
 <text v-if="flags.ma || flags.boll || flags.cd" class="quiet">{{flags.ma ? '均线 MA5/10/20/30　':''}}{{flags.boll ? '布林线 BOLL(20,2)　':''}}{{flags.cd ? '蓝色标记：上一 CD':''}}</text>
</view></template>
<script setup>
import {last} from '../lib/domain.mjs'
import {computed} from 'vue'
import {yuan,dateText} from '../lib/domain.mjs'
const p=defineProps({points:Array,history:Array,flags:Object,cd:Number,modelValue:Number})
defineEmits(['update:modelValue'])
const quote=computed(()=>p.points.find(x=>Number(x.time)===p.modelValue) || last(p.points))
const maxVolume=computed(()=>Math.max(1,...p.points.map(x=>Number(x.volume || 0))))
const colors=['#edc481','#bfa3fc','#a8caff','#77dccc']
function marks(point){return [...(p.flags.ma ? point.ma.map((value,i)=>({key:`ma${i}`,value,color:colors[i]})):[]),...(p.flags.boll ? point.boll.map((value,i)=>({key:`boll${i}`,value,color:'#d58dcc'})):[])].filter(x=>x.value!=null)}
const average=list=>list.reduce((sum,x)=>sum+x,0)/list.length
const enriched=computed(()=>{const source=p.history || p.points;const first=source.findIndex(x=>x.time===p.points[0]?.time);return p.points.map((x,i)=>{const end=first+i+1;const closings=n=>end>=n ? source.slice(end-n,end).map(v=>Number(v.close)):[];const ma=[5,10,20,30].map(n=>{const c=closings(n);return c.length ? average(c):null});const c20=closings(20);const center=c20.length ? average(c20):null;const spread=center==null ? 0:2*Math.sqrt(average(c20.map(c=>(c-center)**2)));return {...x,ma,boll:center==null?[]:[center-spread,center,center+spread]}})})
const bounds=computed(()=>{const values=enriched.value.flatMap(x=>[Number(x.low),Number(x.high),...marks(x).map(m=>m.value)]);const lo=Math.min(...values),hi=Math.max(...values);return {lo,hi:hi>lo?hi:lo+1}})
function y(price){return 94-(Number(price)-bounds.value.lo)/(bounds.value.hi-bounds.value.lo)*88}
const cdIndex=computed(()=>Number(p.points[0]?.time)<=p.cd && Number(last(p.points)?.time)>=p.cd ? p.points.findIndex(point=>Number(point.time)>=p.cd):-1)
</script>
<style scoped>.quote text{display:block}.candles{height:185px;display:flex;background:repeating-linear-gradient(to bottom,transparent 0 44px,#293d52 45px,transparent 46px);margin-top:7px}.candle,.vcol{position:relative;flex:1;min-width:0}.up{color:#fa8793}.down{color:#63daba}.wick,.body,.indicator{position:absolute;background:currentColor}.wick{left:50%;width:1px}.body{left:21%;width:58%}.indicator{left:0;width:100%;height:1px}.focused{background:#233951}.cd{border-left:1px dashed #8bbdff}.volume{height:48px;display:flex;border-top:1px solid #48627b}.vcol view{position:absolute;bottom:0;left:15%;width:70%}</style>
