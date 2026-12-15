<template><app-shell title="求购监控" eyebrow="CS2 / 市场观察" tab-page><view class="stack">
 <view class="glass panel-pad"><text class="section-title">饰品求购排行</text><text class="subtle block">按筛选时间内求购过该饰品的用户数排行。</text></view>
 <filter-segments v-model="preset" :options="presets" label="求购日期预设" />
 <date-field v-model="range" mode="range" label="自定义日期范围" />
 <category-field v-model="category" :tree="tree || []" :counts="counts" other />
 <load-state :error="treeError" @retry="loadTree" />
 <load-state :loading="loading" :error="error" :empty="!filtered.length ? '没有符合条件的求购记录' : ''" @retry="load" />
 <view v-for="(entry,i) in visible" :key="entry.youpinId" class="line-row row rank-row"><text class="num quiet rank">{{(page-1)*size+i+1}}</text><item-thumb :item="entry" /><button class="flex-1 rank-name" @click="details(entry)"><text class="block">{{entry.commodityName || '未命名饰品'}}</text><text class="quiet">{{entry.categoryNames || '其他'}} · {{entry.userCount}} 名求购用户</text></button><external-link :url="youpin(entry.youpinId)" label="悠悠" /></view>
 <page-nav v-if="filtered.length" :page="page" :pages="pages" :total="filtered.length" @change="page=$event" />
</view></app-shell></template>
<script setup>
import {computed,ref,watch} from 'vue'
import AppShell from '../../components/app-shell.vue'
import FilterSegments from '../../components/filter-segments.vue'
import DateField from '../../components/date-field.vue'
import CategoryField from '../../components/category-field.vue'
import LoadState from '../../components/load-state.vue'
import PageNav from '../../components/page-nav.vue'
import ItemThumb from '../../components/item-thumb.vue'
import ExternalLink from '../../components/external-link.vue'
import {useLoad} from '../../lib/load.js'
import {api} from '../../lib/api.js'
import {date,categoryMatch,countCategories,youpin} from '../../lib/domain.mjs'
import {go} from '../../lib/nav.js'
import {useOverlayBack} from '../../lib/overlay.js'
useOverlayBack()
const presets=[{label:'近3天',value:3},{label:'近7天',value:7},{label:'近14天',value:14},{label:'近一个月',value:30}]
function dates(n){const end=new Date(),start=new Date(end);start.setDate(start.getDate()-n+1);return [date(start),date(end)]}
const range=ref(dates(30)),category=ref(null),page=ref(1),size=20
const preset=computed({get:()=>presets.find(x=>dates(x.value).join()===range.value.join())?.value,set:n=>{range.value=dates(n)}})
const {data,loading,error,load}=useLoad(()=>api.watch({start:range.value[0],end:range.value[1]})),{data:tree,error:treeError,load:loadTree}=useLoad(()=>api.categories())
const filtered=computed(()=>(data.value || []).filter(row=>categoryMatch(row,category.value)).sort((a,b)=>Number(b.userCount)-Number(a.userCount)))
const counts=computed(()=>countCategories(data.value || [],tree.value || [])),pages=computed(()=>Math.max(1,Math.ceil(filtered.value.length/size))),visible=computed(()=>filtered.value.slice((page.value-1)*size,page.value*size))
watch(range,()=>{page.value=1;data.value=null;load()});watch(category,()=>page.value=1);watch(pages,count=>{if(page.value>count)page.value=count})
function details(row){if(row.youpinId)go('watch-detail',{id:row.youpinId,name:row.commodityName || '饰品',start:range.value[0],end:range.value[1]})}
</script>
<style scoped>.rank-row{min-height:58px}.rank-name{text-align:left;min-height:44px}.rank{min-width:19px;flex-shrink:0}</style>
