<template><app-shell :title="dayMode ? '当日流水' : '交易详情'" fallback="trades"><view class="stack">
 <trade-list v-if="dayMode" v-model="filters"/>
 <template v-else-if="record">
  <view class="glass panel-pad"><text class="kicker">{{sale ? '卖出记录':'购入记录'}}</text><text class="num trade-total block">{{yuan(record.price)}}</text><text>{{record.itemName}}</text></view>
  <view class="panel panel-pad stack"><view v-for="field in fields" :key="field.label" class="row between"><text class="subtle">{{field.label}}</text><text class="num" :class="field.tone">{{field.value}}</text></view></view>
  <view class="secondary-actions"><button class="btn btn-secondary" @click="edit">编辑记录</button><button class="btn btn-danger" @click="removing=true">删除记录</button></view>
  <text v-if="error" class="error-text" role="alert">{{error}}</text>
  <bottom-sheet title="编辑交易" :open="editing" @close="editing=false"><view class="stack"><form-field v-model="price" label="交易价格" type="digit"/><date-field v-model="when" label="交易时间" mode="time"/><form-field v-if="sale" v-model="fee" label="平台服务费率（%）" type="digit"/><text v-if="error" class="error-text">{{error}}</text></view><template #footer><button class="btn btn-primary" :disabled="busy" @click="save">保存修改</button></template></bottom-sheet>
  <confirm-sheet :open="removing" title="删除该笔交易？" message="删除可能改变库存和盈亏。该操作不可撤销。" danger @close="removing=false" @confirm="remove" />
 </template><empty-state v-else title="未找到该笔交易" message="返回流水列表，重新选择记录。" />
</view></app-shell></template>
<script setup>
import {computed,nextTick,ref} from 'vue'
import {onLoad} from '@dcloudio/uni-app'
import AppShell from '../../components/app-shell.vue'
import TradeList from '../../components/trade-list.vue'
import EmptyState from '../../components/empty-state.vue'
import BottomSheet from '../../components/bottom-sheet.vue'
import ConfirmSheet from '../../components/confirm-sheet.vue'
import FormField from '../../components/form-field.vue'
import DateField from '../../components/date-field.vue'
import {api} from '../../lib/api.js'
import {opener,back} from '../../lib/nav.js'
import {yuan,tone,rate,dateText,positiveMoney,validFee} from '../../lib/domain.mjs'
import {useOverlayBack} from '../../lib/overlay.js'
const record=ref(null),dayMode=ref(false),filters=ref({}),editing=ref(false),removing=ref(false),busy=ref(false),error=ref(''),price=ref(''),fee=ref(''),when=ref('')
useOverlayBack();onLoad(q=>{if(/^\d{4}-\d{2}-\d{2}$/.test(q.date)){dayMode.value=true;filters.value={startDate:q.date,endDate:q.date}}else opener()?.on('record',value=>record.value=value)})
const sale=computed(()=>record.value?.transactionType==='SELL')
const fields=computed(()=>{const r=record.value || {};return [{label:'成交时间',value:dateText(r.transactionTime)},{label:'饰品类型',value:r.typeName || '—'},{label:'计数类型',value:r.counterType || '—'},{label:'磨损',value:r.wearLevel || '—'},...(sale.value ? [{label:'服务费率',value:rate(r.platformFeeRate)},{label:'盈亏',value:yuan(r.profit,true),tone:tone(r.profit)},{label:'盈亏率',value:rate(r.profitRate),tone:tone(r.profitRate)}]:[])]})
function edit(){error.value='';price.value=String(record.value.price);fee.value=String(record.value.platformFeeRate ?? '0');when.value=dateText(record.value.transactionTime);editing.value=true}
async function save(){if(busy.value)return;error.value='';if(!positiveMoney(price.value)||!when.value||(sale.value&&!validFee(fee.value))){error.value='请检查价格、时间或费率';return}busy.value=true;try{await api.edit({id:record.value.id,price:Number(price.value),transactionTime:when.value,...(sale.value ? {platformFeeRate:Number(fee.value)}:{})});editing.value=false;await nextTick();uni.showToast({title:'已保存修改',icon:'success'});back('trades')}catch(e){error.value=e.message}finally{busy.value=false}}
async function remove(){if(busy.value)return;removing.value=false;busy.value=true;error.value='';try{await api.remove(record.value.id);uni.showToast({title:'已删除记录',icon:'success'});back('trades')}catch(e){error.value=e.message}finally{busy.value=false}}
</script>
<style scoped>.trade-total{font-size:33px;font-weight:750;overflow-wrap:anywhere}</style>
