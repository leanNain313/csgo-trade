<template><app-shell :title="rows.length>1 ? '批量售卖' : '登记售卖'" fallback="inventory"><view class="stack">
 <view class="notice">只登记卖出流水，不会在平台上架。</view>
 <empty-state v-if="!rows.length" title="请先选择库存饰品" />
 <template v-else>
 <view class="panel panel-pad stack"><date-field v-model="when" label="卖出时间" mode="time"/><form-field v-model="fee" label="平台服务费率（%）" type="digit" :maxlength="6"/>
 <template v-if="rows.length>1"><form-field v-model="uniform" label="统一售价" type="digit"/><button class="btn btn-secondary" @click="applyUniform">应用到全部</button></template></view>
 <view v-for="row in rows" :key="row.item.id" class="panel panel-pad stack"><view><text class="section-title">{{row.item.itemName}}</text><text class="subtle block">{{row.item.wearLevel || '—'}} · 成本 {{yuan(row.item.purchasePrice)}} · #{{row.item.id}}</text></view><form-field v-model="row.price" label="卖出价格" type="digit" :error="row.error"/><text v-if="row.unavailable" class="error-text">该库存已不可售卖</text><text class="subtle">预计到手 {{yuan(net(row))}} · 预计盈亏 {{yuan(pnl(row),true)}}</text></view>
 <view class="glass panel-pad stat-grid"><view v-for="metric in metrics" :key="metric.label"><text class="info-label">{{metric.label}}</text><text class="num stat-value">{{yuan(metric.value)}}</text></view></view>
 <text v-if="error" class="error-text" role="alert">{{error}}</text><button class="btn btn-primary" :disabled="busy || needsReselection" @click="check">确认售卖</button><button v-if="needsReselection" class="btn btn-secondary" @click="back('inventory')">返回并重新选择库存</button>
 </template>
 <confirm-sheet :open="confirm" title="登记售卖" :message="`将登记 ${rows.length} 件饰品的卖出流水。`" @close="confirm=false" @confirm="save" />
</view></app-shell></template>
<script setup>
import {computed,ref} from 'vue'
import {onLoad} from '@dcloudio/uni-app'
import AppShell from '../../components/app-shell.vue'
import FormField from '../../components/form-field.vue'
import DateField from '../../components/date-field.vue'
import ConfirmSheet from '../../components/confirm-sheet.vue'
import EmptyState from '../../components/empty-state.vue'
import {api} from '../../lib/api.js'
import {back,opener} from '../../lib/nav.js'
import {yuan,timestamp,positiveMoney,validFee} from '../../lib/domain.mjs'
import {useOverlayBack} from '../../lib/overlay.js'
const rows=ref([]),fee=ref('1'),when=ref(timestamp()),uniform=ref(''),error=ref(''),confirm=ref(false),busy=ref(false),needsReselection=ref(false)
useOverlayBack();onLoad(()=>{opener()?.on('items',items=>{rows.value=[...new Map((items || []).map(item=>[item.id,item])).values()].map(item=>({item,price:String(item.currentPrice ?? item.purchasePrice ?? ''),error:''}))})})
const net=row=>positiveMoney(row.price) && validFee(fee.value) ? Number(row.price)*(1-Number(fee.value)/100):null
const pnl=row=>net(row)==null || row.item.purchasePrice==null ? null : net(row)-Number(row.item.purchasePrice)
const sum=fn=>{const vals=rows.value.map(fn);return vals.some(x=>x==null)?null:vals.reduce((a,b)=>a+b,0)}
const metrics=computed(()=>[{label:'合计卖出价',value:sum(r=>positiveMoney(r.price)?Number(r.price):null)},{label:'总购入成本',value:sum(r=>r.item.purchasePrice==null?null:Number(r.item.purchasePrice))},{label:'预计到手',value:sum(net)},{label:'预计盈亏',value:sum(pnl)}])
function applyUniform(){if(!positiveMoney(uniform.value)){error.value='请输入有效的统一售价';return}error.value='';rows.value.forEach(row=>{row.price=uniform.value;row.error=''})}
function check(){error.value='';let valid=true;for(const row of rows.value){row.error=positiveMoney(row.price)?'':'请输入大于零、最多两位小数的价格';if(row.error)valid=false}if(!when.value || !validFee(fee.value)){error.value='请选择时间并输入 0–100% 的有效费率';return}if(valid)confirm.value=true}
async function save(){
 if(busy.value || needsReselection.value)return
 confirm.value=false;busy.value=true
 try{
  const items=rows.value.map(r=>({itemId:r.item.id,price:Number(r.price),platformFeeRate:Number(fee.value),transactionTime:when.value}))
  if(items.length===1)await api.sell(items[0]);else await api.batchSell(items)
  uni.showToast({title:'已登记售卖',icon:'success'});back('inventory')
 }catch(e){
  error.value=e.message
  if([404,409].includes(e.code)){
   needsReselection.value=true
   try{
    const groups=await api.groups()
    const current=new Set((groups || []).flatMap(group=>group.items || []).map(item=>item.id))
    rows.value.forEach(row=>{row.unavailable=!current.has(row.item.id)})
    error.value=`${e.message}。库存已刷新，请重新选择。`
   }catch{error.value=`${e.message}。请返回刷新库存后重新选择。`}
  }
 }finally{busy.value=false}
}
</script>
