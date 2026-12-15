<template><app-shell title="我的" eyebrow="CS2 / 个人资金" tab-page><view class="stack">
 <load-state :loading="loading" :error="error" @retry="load" />
 <template v-if="data"><view class="glass stat-grid metrics-card"><view v-for="m in main" :key="m.label"><text class="info-label">{{m.label}}</text><text class="num stat-value">{{m.value}}</text></view></view>
 <view class="secondary-actions"><button class="btn btn-primary" @click="open('ADD')">增加本金</button><button class="btn btn-secondary" @click="open('SUB')">减少本金</button></view>
 <view class="panel panel-pad"><view v-for="m in breakdown" :key="m.label" class="row between line-row"><text class="subtle">{{m.label}}</text><text class="num" :class="m.tone">{{m.value}}</text></view></view>
 <view class="list-head"><text class="section-title">本金变动记录</text></view>
 <empty-state v-if="!data.principalLogs?.length" title="还没有本金变动" />
 <view v-for="entry in data.principalLogs || []" :key="entry.id" class="line-row"><view class="row between"><text>{{entry.changeType==='ADD' ? '增加':'减少'}}</text><text class="num" :class="entry.changeType==='ADD' ? 'gain':'loss'">{{yuan((entry.changeType==='ADD' ? 1:-1)*Number(entry.amount),true)}}</text></view><text class="quiet block">调整后 {{yuan(entry.principalAfter)}} · {{dateText(entry.createTime)}}</text><text v-if="entry.remark" class="subtle">{{entry.remark}}</text></view></template>
 <profit-calendar unrealized />
 <view class="panel panel-pad row between"><text>{{user?.username}}</text><button class="ghost" @click="signout=true">退出登录</button></view>
 <bottom-sheet :title="kind==='ADD' ? '增加本金':'减少本金'" :open="edit" @close="close"><view class="stack"><text class="subtle">仅更新系统中的本金记录，不涉及充值或提现。</text><form-field v-model="amount" label="金额" type="digit" /><form-field v-model="remark" label="备注（选填）" :maxlength="200"/><text v-if="actionError" class="error-text">{{actionError}}</text></view><template #footer><button class="btn btn-primary" :disabled="busy" @click="save">确认调整</button></template></bottom-sheet>
 <confirm-sheet :open="signout" title="退出登录？" message="退出后，需重新登录才能查看系统数据。" @close="signout=false" @confirm="logout" />
</view></app-shell></template>
<script setup>
import {computed,ref} from 'vue'
import AppShell from '../../components/app-shell.vue'
import LoadState from '../../components/load-state.vue'
import EmptyState from '../../components/empty-state.vue'
import ProfitCalendar from '../../components/profit-calendar.vue'
import BottomSheet from '../../components/bottom-sheet.vue'
import ConfirmSheet from '../../components/confirm-sheet.vue'
import FormField from '../../components/form-field.vue'
import {api} from '../../lib/api.js'
import {useLoad} from '../../lib/load.js'
import {clearSession,requireLogin,user} from '../../lib/session.js'
import {yuan,dateText,positiveMoney} from '../../lib/domain.mjs'
import {useOverlayBack} from '../../lib/overlay.js'
useOverlayBack()
const {data,loading,error,load}=useLoad(()=>api.profile())
const kind=ref('ADD'),edit=ref(false),amount=ref(''),remark=ref(''),actionError=ref(''),busy=ref(false),signout=ref(false)
const main=computed(()=>[['本金','principal'],['剩余本金','remainingPrincipal'],['目前总金额','totalAmount']].map(([label,key])=>({label,value:yuan(data.value?.[key])})))
const breakdown=computed(()=>{const d=data.value || {};return [...[['卖出净亏损','loss'],['已实现盈利','realizedProfit','gain'],['已实现亏损','realizedLoss','loss'],['库存浮盈','floatingProfit','gain'],['库存浮亏','floatingLoss','loss'],['在库购入价','inventoryCost'],['实时库存市值','inventoryMarketValue']].map(([label,key,tone])=>({label,value:yuan(d[key]),tone})),{label:'库存报价情况',value:`在库 ${d.inventoryCount ?? 0} 件 / 有报价 ${d.pricedCount ?? 0} 件`}]} )
function open(type){kind.value=type;amount.value='';remark.value='';actionError.value='';edit.value=true}function close(){if(!busy.value)edit.value=false}
async function save(){if(busy.value)return;actionError.value='';if(!positiveMoney(amount.value)){actionError.value='请输入大于零、最多两位小数的金额';return}busy.value=true;try{data.value=await api.principal({changeType:kind.value,amount:Number(amount.value),remark:remark.value.trim() || undefined});edit.value=false;uni.showToast({title:'本金已调整',icon:'success'})}catch(e){actionError.value=e.message}finally{busy.value=false}}
async function logout(){if(busy.value)return;busy.value=true;signout.value=false;void api.logout().catch(()=>{});clearSession();requireLogin({resume:false})}
</script>
