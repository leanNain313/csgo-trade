<template><app-shell title="库存详情" fallback="inventory"><view class="stack">
  <load-state :loading="loading" :error="error" :empty="!group ? '此分组没有可用库存' : ''" @retry="load" />
  <template v-if="group"><view class="panel panel-pad stack"><item-thumb :item="group" wide/><text class="section-title">{{group.itemName}}</text><text class="subtle">{{group.wearLevel || '—'}} · {{group.count}} 件 · 市价 {{yuan(group.currentPrice)}}</text><button v-if="group.goodId" class="btn btn-secondary" @click="go('kline',{id:group.goodId,name:group.itemName})">查看饰品 K 线</button><text v-else class="quiet">请先绑定目录，再查看 K 线。</text></view>
  <view class="row between"><text class="section-title">单件库存 · 已选 {{selected.size}}</text><button class="ghost" @click="toggleAll">{{selected.size === group.items.length ? '清空选择' : '全选'}}</button></view>
  <check-row v-for="item in group.items" :key="item.id" :model-value="selected.has(item.id)" :title="`${item.counterType || '普通'} · ${item.wearLevel || '—'} · #${item.id}`" :description="`${dateText(item.purchaseTime)} · ${yuan(item.purchasePrice)} · ${cooldownLabel([item])}`" @update:model-value="mark(item.id,$event)">
    <view class="stack actions"><text v-if="item.goodId" class="quiet">已绑定目录</text><button v-else class="ghost" :disabled="binding" @click="bind(item)">绑定目录</button><button class="ghost" @click="openWith('sell','items',[item])">售卖</button></view>
  </check-row>
  <text v-if="bindError" class="error-text">{{bindError}}</text><button v-if="selected.size" class="btn btn-primary" @click="openWith('sell','items',group.items.filter(i=>selected.has(i.id)))">售卖所选 {{selected.size}} 件</button>
  </template>
</view></app-shell></template>
<script setup>
import { ref,computed,watch } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import AppShell from '../../components/app-shell.vue'
import ItemThumb from '../../components/item-thumb.vue'
import CheckRow from '../../components/check-row.vue'
import LoadState from '../../components/load-state.vue'
import {api} from '../../lib/api.js'
import {useLoad} from '../../lib/load.js'
import {groupsKey,cooldownLabel,yuan,dateText} from '../../lib/domain.mjs'
import {go,openWith,chooseItem} from '../../lib/nav.js'
const key=ref(''),selected=ref(new Set()),binding=ref(false),bindError=ref('')
onLoad(options=>{key.value=options.key || ''})
const {data,loading,error,load}=useLoad(()=>api.groups())
const group=computed(()=>(data.value || []).find(g=>groupsKey(g)===key.value))
watch(group,value=>{const live=new Set(value?.items.map(i=>i.id));selected.value=new Set([...selected.value].filter(id=>live.has(id)))})
function mark(id,yes){if(yes)selected.value.add(id);else selected.value.delete(id)}
function toggleAll(){selected.value=selected.value.size===group.value.items.length ? new Set():new Set(group.value.items.map(i=>i.id))}
function bind(item){if(binding.value)return;chooseItem(async entry=>{if(binding.value)return;binding.value=true;bindError.value='';try{await api.bind(item.id,entry.goodId);key.value=groupsKey({goodId:entry.goodId,wearLevel:entry.wearLevel || item.wearLevel});await load();uni.showToast({title:'已绑定目录',icon:'success'})}catch(e){bindError.value=e.message}finally{binding.value=false}})}
</script>
<style scoped>.actions{gap:0;flex-shrink:0}.actions .ghost{min-height:32px}</style>
