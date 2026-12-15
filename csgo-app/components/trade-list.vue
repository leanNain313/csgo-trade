<template><view class="stack">
 <view class="list-head"><text class="section-title">交易流水</text><button class="ghost" @click="openFilter">筛选</button></view>
 <view v-if="active" class="row between"><text class="subtle">{{modelValue.itemName || '全部饰品'}} {{modelValue.startDate ? `· ${modelValue.startDate} 至 ${modelValue.endDate}`:''}}</text><button class="ghost" @click="resetFilters">清除筛选</button></view>
 <load-state :loading="loading" :error="error" :empty="!data?.records?.length ? '没有符合条件的交易' : ''" @retry="load" />
 <trade-row v-for="row in data?.records || []" :key="row.id" :trade="row" @open="row=>openWith('trade-detail','record',row)" />
 <page-nav v-if="data?.total" :page="current" :pages="Number(data.pages)" :total="Number(data.total)" @change="changePage" />
 <bottom-sheet :open="filterOpen" title="交易筛选" @close="filterOpen=false"><view class="stack"><search-field v-model="draft.itemName" placeholder="输入饰品名称"/><choice-field v-model="draft.transactionType" :options="kinds" label="交易类型"/><choice-field v-model="draft.itemTypeId" :options="typeOptions" label="饰品类型"/><date-field v-model="range" mode="range" label="交易日期范围"/><text v-if="typesError" class="error-text">{{typesError}}</text></view><template #footer><view class="stat-grid"><button class="btn btn-secondary" @click="clearDraft">重置</button><button class="btn btn-primary" @click="apply">应用</button></view></template></bottom-sheet>
</view></template>
<script setup>
import {computed,ref,watch,onMounted} from 'vue'
import LoadState from './load-state.vue'
import PageNav from './page-nav.vue'
import TradeRow from './trade-row.vue'
import BottomSheet from './bottom-sheet.vue'
import SearchField from './search-field.vue'
import ChoiceField from './choice-field.vue'
import DateField from './date-field.vue'
import {api} from '../lib/api.js'
import {useLoad} from '../lib/load.js'
import {openWith} from '../lib/nav.js'
import {onShow} from '@dcloudio/uni-app'
const p=defineProps({modelValue:{type:Object,default:()=>({})}})
const emit=defineEmits(['update:modelValue'])
const current=ref(1),filterOpen=ref(false),draft=ref({}),range=ref([])
const {data,loading,error,load}=useLoad(()=>api.trades({...p.modelValue,current:current.value,size:20}),{auto:false})
const {data:types,error:typesError,load:loadTypes}=useLoad(()=>api.types(),{auto:false})
const typeOptions=computed(()=>[{label:'全部饰品类型',value:''},...(types.value || []).map(t=>({label:t.typeName,value:t.id}))])
const kinds=[{label:'全部交易类型',value:''},{label:'购入',value:'BUY'},{label:'售卖',value:'SELL'}]
const active=computed(()=>Object.values(p.modelValue).some(Boolean))
// AppShell mounts this slot only after successful authentication.
let mounted=false
onMounted(()=>{mounted=true;load()});onShow(()=>{if(mounted)load()})
watch(()=>p.modelValue,()=>{current.value=1;load()})
watch(data,result=>{if(result && current.value>Math.max(1,Number(result.pages))){current.value=Math.max(1,Number(result.pages));load()}})
function changePage(page){current.value=page;load()}
function openFilter(){draft.value={...p.modelValue};range.value=[p.modelValue.startDate || '',p.modelValue.endDate || ''];filterOpen.value=true;if(!types.value)loadTypes()}
function clearDraft(){draft.value={};range.value=['','']}
function resetFilters(){emit('update:modelValue',{})}
function apply(){filterOpen.value=false;emit('update:modelValue',{...draft.value,itemName:draft.value.itemName?.trim(),startDate:range.value[0],endDate:range.value[1]})}
</script>
