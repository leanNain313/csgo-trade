<template><app-shell title="选择库存" fallback="trades"><view class="stack">
 <search-field v-model="keyword" /><load-state :loading="loading" :error="error" :empty="!filtered.length ? '没有可选库存' : ''" @retry="load" />
 <check-row v-for="item in filtered" :key="item.id" :model-value="selected.has(item.id)" :title="item.itemName" :description="`#${item.id} · ${item.wearLevel || '—'} · 成本 ${yuan(item.purchasePrice)}`" @update:model-value="set(item.id,$event)" />
 <button class="btn btn-primary" :disabled="!selected.size || !!error || loading" @click="complete">确认选择 {{selected.size}} 件</button>
</view></app-shell></template>
<script setup>
import { computed,ref,watch } from 'vue'
import AppShell from '../../components/app-shell.vue'
import SearchField from '../../components/search-field.vue'
import CheckRow from '../../components/check-row.vue'
import LoadState from '../../components/load-state.vue'
import { api } from '../../lib/api.js'
import { useLoad } from '../../lib/load.js'
import { yuan } from '../../lib/domain.mjs'
import { openWith } from '../../lib/nav.js'
const {data,loading,error,load}=useLoad(()=>api.groups())
const keyword=ref(''),selected=ref(new Set())
const all=computed(()=>(data.value || []).flatMap(g=>g.items || []))
const filtered=computed(()=>all.value.filter(item=>`${item.itemName} ${item.marketHashName || ''}`.toLowerCase().includes(keyword.value.trim().toLowerCase())))
watch(all,items=>{const available=new Set(items.map(item=>item.id));selected.value=new Set([...selected.value].filter(id=>available.has(id)))})
function set(id,yes){if(yes)selected.value.add(id);else selected.value.delete(id)}
function complete(){const items=all.value.filter(item=>selected.value.has(item.id));if(items.length)openWith('sell','items',items)}
</script>
