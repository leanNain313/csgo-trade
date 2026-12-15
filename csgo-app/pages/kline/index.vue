<template><app-shell title="饰品行情" fallback="inventory"><view class="stack">
 <view class="glass panel-pad"><text class="section-title">{{name || '饰品行情'}}</text><text class="subtle block">已记录的市场行情 · CNY</text></view>
 <filter-segments v-model="period" label="K 线周期" :options="periods" />
 <view class="secondary-actions"><button v-for="option in indicators" :key="option.key" class="btn btn-secondary" :aria-pressed="flags[option.key]" @click="flags[option.key]=!flags[option.key]">{{flags[option.key] ? '✓ ':''}}{{option.label}}</button></view>
 <load-state :loading="loading" :error="error" :empty="!points.length ? '暂无此周期的行情' : ''" @retry="load" />
 <view v-if="points.length" class="panel panel-pad stack"><kline-chart :points="windowPoints" :history="points" :flags="flags" v-model="selected" :cd="cd"/>
 <view class="row between"><button class="ghost" :disabled="offset+40>=points.length" @click="move(30)">‹ 较早</button><text class="subtle">{{windowPoints.length}} 根 / 已加载 {{points.length}} 根</text><button class="ghost" :disabled="!offset" @click="move(-30)">较新 ›</button></view></view>
 <button v-if="more" class="btn btn-secondary" :disabled="loading || oldBusy" @click="older">{{oldBusy ? '加载中…' : '加载更早的行情'}}</button><text v-if="oldError" class="error-text">{{oldError}}</text>
</view></app-shell></template>
<script setup>
import {computed,ref,reactive,watch} from 'vue'
import {onLoad,onShow} from '@dcloudio/uni-app'
import AppShell from '../../components/app-shell.vue'
import FilterSegments from '../../components/filter-segments.vue'
import LoadState from '../../components/load-state.vue'
import KlineChart from '../../components/kline-chart.vue'
import {last} from '../../lib/domain.mjs'
import {api} from '../../lib/api.js'
import {ensureSession} from '../../lib/request.js'
const periods=[{label:'1小时',value:'1hour'},{label:'4小时',value:'4hour'},{label:'日K',value:'1day'},{label:'周K',value:'1week'}]
const indicators=[{key:'ma',label:'均线'},{key:'boll',label:'布林线'},{key:'cd',label:'上一CD'}]
const period=ref('1day'),flags=reactive({ma:false,boll:false,cd:false}),name=ref(''),id=ref(''),points=ref([]),more=ref(false),loading=ref(false),error=ref(''),oldBusy=ref(false),oldError=ref(''),offset=ref(0),selected=ref(0)
let generation=0
onLoad(q=>{id.value=q.id || '';name.value=q.name || ''});onShow(load);watch(period,load)
const windowPoints=computed(()=>{const end=points.value.length-offset.value;return points.value.slice(Math.max(0,end-40),end)})
const cd=computed(()=>{const latest=last(points.value);if(!latest)return 0;const cutoff=new Date(Number(latest.time));cutoff.setDate(cutoff.getDate()-7);return +cutoff})
function move(delta){offset.value=Math.max(0,Math.min(Math.max(0,points.value.length-40),offset.value+delta));selected.value=0}
const normalize=rows=>[...new Map(rows.filter(p=>p.time!=null).map(p=>[Number(p.time),p])).values()].sort((a,b)=>Number(a.time)-Number(b.time))
async function load(){const seq=++generation;points.value=[];loading.value=true;error.value='';oldError.value='';oldBusy.value=false;more.value=false;selected.value=0;offset.value=0;try{if(!id.value || !await ensureSession())return;const result=await api.kline(id.value,period.value);if(seq===generation){points.value=normalize(result?.points || []);more.value=!!result?.hasMore}}catch(e){if(seq===generation)error.value=e.message}finally{if(seq===generation)loading.value=false}}
async function older(){if(!more.value||loading.value||oldBusy.value||!points.value.length)return;const seq=generation;oldBusy.value=true;oldError.value='';try{const result=await api.kline(id.value,period.value,points.value[0].time);if(seq!==generation)return;const merged=normalize([...(result?.points || []),...points.value]);const changed=merged.length-points.value.length;points.value=merged;more.value=!!result?.hasMore && changed>0;move(30)}catch(e){if(seq===generation)oldError.value=e.message}finally{if(seq===generation)oldBusy.value=false}}
</script>
