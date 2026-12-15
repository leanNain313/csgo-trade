<template><app-shell title="数据统计" eyebrow="CS2 / 盈亏分析" fallback="index"><view class="stack">
  <date-field v-model="draft" mode="range" label="选择统计日期范围（默认不限）"/><view class="secondary-actions"><button class="btn btn-primary" @click="apply">查询</button><button class="btn btn-secondary" @click="clear">清除日期</button></view>
  <load-state :loading="loading" :error="error" @retry="load" />
  <template v-if="data"><view class="glass stat-grid metrics-card"><view v-for="m in metrics" :key="m.name"><text class="info-label">{{m.name}}</text><text class="num stat-value" :class="m.tone">{{m.value}}</text></view></view>
  <report-chart title="购入金额流水" :values="data.purchaseChart || []"/><report-chart title="卖出金额流水" :values="data.sellChart || []"/><report-chart title="利润流水" :values="data.profitChart || []"/><report-chart title="各类型利润占比" :values="data.profitByType || []" grouped />
  <view v-if="data.profitByType?.length" class="panel panel-pad"><view v-for="entry in data.profitByType" :key="entry.name" class="line-row row between"><text>{{entry.name}}</text><text class="num" :class="tone(entry.value)">{{yuan(entry.value,true)}} · {{share(entry.value)}}</text></view></view></template>
  <profit-calendar />
</view></app-shell></template>
<script setup>
import {computed,ref} from 'vue'
import AppShell from '../../components/app-shell.vue'
import DateField from '../../components/date-field.vue'
import ReportChart from '../../components/report-chart.vue'
import ProfitCalendar from '../../components/profit-calendar.vue'
import LoadState from '../../components/load-state.vue'
import {useLoad} from '../../lib/load.js'
import {api} from '../../lib/api.js'
import {yuan,tone,rate} from '../../lib/domain.mjs'
import {useOverlayBack} from '../../lib/overlay.js'
useOverlayBack()
const draft=ref(['','']),range=ref(['',''])
const {data,loading,error,load}=useLoad(()=>api.statistics({startDate:range.value[0],endDate:range.value[1]}))
function apply(){range.value=[...draft.value];load()}function clear(){draft.value=['',''];apply()}
const metrics=computed(()=>{const d=data.value;return d ? [{name:'购买总额',value:yuan(d.totalPurchase)},{name:'卖出总额',value:yuan(d.totalSell)},{name:'盈亏总计',value:`${yuan(d.totalProfit,true)} · ${rate(d.totalProfitRate)}`,tone:tone(d.totalProfit)},{name:'库存总价',value:yuan(d.inventoryValue)}]:[]})
const total=computed(()=>(data.value?.profitByType || []).reduce((sum,item)=>sum+Number(item.value),0))
const share=value=>total.value===0?'—':rate(Number(value)/total.value*100)
</script>
