<template><app-shell :title="batch ? '批量购入' : '单个购入'" fallback="trades"><view class="stack">
 <text class="notice">从系统目录点选饰品。购入只记账，不向平台下单。</text>
 <view v-for="(row,i) in rows" :key="row.key" class="panel panel-pad stack" :id="`purchase-${row.key}`">
  <view class="row between"><text class="section-title">{{batch ? `饰品 ${i+1}` : '购入信息'}}</text><button v-if="batch && rows.length>1" class="ghost" @click="rows.splice(i,1)">删除此行</button></view>
  <view><text class="field-label">系统饰品</text><button class="field-box" @click="select(row)"><text class="ellipsis">{{row.item?.name || '选择系统饰品'}}</text><ui-icon name="chevron" :size="15" /></button><text v-if="row.item" class="quiet">{{row.item.marketHashName}}</text><button v-if="row.item" class="ghost" @click="row.item=null">清除选择</button></view>
  <view class="stat-grid"><choice-field v-model="row.counterType" label="计数类型" :options="counters"/><choice-field v-model="row.wearLevel" label="磨损程度" :options="wears"/></view>
  <form-field v-model="row.price" label="购入单价" type="digit" :maxlength="12" />
  <date-field v-model="row.transactionTime" mode="time" label="购入时间" />
  <text v-if="row.error" class="error-text" role="alert">{{row.error}}</text>
 </view>
 <button v-if="batch" class="btn btn-secondary" @click="rows.push(create())">添加饰品</button>
 <text v-if="error" class="error-text" role="alert">{{error}}</text>
 <view class="stat-grid"><button class="btn btn-secondary" :disabled="busy" @click="reset">重置</button><button class="btn btn-primary" :disabled="busy" @click="submit">{{busy ? '保存中…' : '确认购入'}}</button></view>
</view></app-shell></template>
<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import AppShell from '../../components/app-shell.vue'
import UiIcon from '../../components/ui-icon.vue'
import ChoiceField from '../../components/choice-field.vue'
import FormField from '../../components/form-field.vue'
import DateField from '../../components/date-field.vue'
import { api } from '../../lib/api.js'
import { WEARS,timestamp,buyPayload } from '../../lib/domain.mjs'
import { chooseItem,back } from '../../lib/nav.js'
import { useOverlayBack } from '../../lib/overlay.js'
const batch=ref(false),busy=ref(false),error=ref(''); let id=0
const create=()=>({key:++id,item:null,counterType:'普通',wearLevel:'崭新出厂',price:'',transactionTime:timestamp(),error:''})
const rows=ref([create()]); const options=list=>list.map(x=>({label:x,value:x}))
const counters=options(['普通','StatTrak']),wears=options(WEARS)
useOverlayBack();onLoad(query=>{batch.value=query.mode==='batch'})
function select(row){chooseItem(item=>{row.item=item;row.error='';if(WEARS.includes(item.wearLevel))row.wearLevel=item.wearLevel;row.counterType=Number(item.isStattrak)===1?'StatTrak':'普通'})}
function reset(){rows.value=[create()];error.value=''}
async function submit(){
 if(busy.value)return; error.value='';const items=[]
 for(const row of rows.value){row.error='';try{items.push(buyPayload(row))}catch(e){row.error=e.message;uni.pageScrollTo({selector:`#purchase-${row.key}`,offsetTop:-10,duration:180});return}}
 busy.value=true;try{if(batch.value)await api.batchPurchase(items);else await api.purchase(items[0]);uni.showToast({title:'已登记购入',icon:'success'});back('trades')}catch(e){error.value=e.message}finally{busy.value=false}
}
</script>
