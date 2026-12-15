<template><app-shell :title="shop ? '逐次求购记录' : '饰品求购用户'" fallback="watch"><view class="stack">
 <view class="glass panel-pad"><text class="section-title">{{name}}</text><text v-if="shopName" class="block">{{shopName}}</text><text class="subtle block">{{range.start ? `${range.start} 至 ${range.end}`:'全部时间'}}</text><external-link :url="youpin(id)" label="打开悠悠饰品"/></view>
 <load-state :loading="loading" :error="error" :empty="!(data || []).length ? '暂无监控记录' : ''" @retry="load" />
 <template v-if="shop"><view v-for="row in visible" :key="row.id" class="panel panel-pad stack record"><view class="row between"><text>{{row.commodityName || name}}</text><text class="quiet">{{dateText(row.purchaseTime)}}</text></view><view class="stat-grid"><text>当时市价 {{yuan(row.marketPrice)}}</text><text>求购价 {{yuan(row.purchasePrice)}}</text><text class="subtle">求购数量 {{row.purchaseQuantity ?? '—'}}</text></view></view></template>
 <template v-else><view v-for="row in visible" :key="row.youpinUserId" class="line-row row"><button class="flex-1 shop" @click="open(row)"><text class="block shop-name">{{row.shopName || '未命名店铺'}}</text><text class="subtle block">悠悠用户 {{row.youpinUserId}} · {{row.hitCount}} 次</text><text class="quiet">{{row.remark}}</text></button><external-link :url="row.shopRoute" label="店铺"/></view></template>
 <page-nav v-if="data?.length" :page="page" :pages="pages" :total="data.length" @change="page=$event" />
</view></app-shell></template>
<script setup>
import {computed,ref,watch} from 'vue'
import {onLoad} from '@dcloudio/uni-app'
import AppShell from '../../components/app-shell.vue'
import PageNav from '../../components/page-nav.vue'
import LoadState from '../../components/load-state.vue'
import ExternalLink from '../../components/external-link.vue'
import {useLoad} from '../../lib/load.js'
import {api} from '../../lib/api.js'
import {youpin,yuan,dateText} from '../../lib/domain.mjs'
import {go} from '../../lib/nav.js'
const id=ref(''),shop=ref(''),name=ref(''),shopName=ref(''),range=ref({}),page=ref(1),size=20
onLoad(options=>{id.value=options.id || '';shop.value=options.shop || '';name.value=options.name || '饰品';shopName.value=options.shopName || '';range.value={start:options.start,end:options.end}})
const {data,loading,error,load}=useLoad(()=>!id.value ? Promise.resolve([]) : shop.value ? api.watchRecords(id.value,shop.value,range.value):api.watchUsers(id.value,range.value))
const pages=computed(()=>Math.max(1,Math.ceil((data.value?.length || 0)/size))),visible=computed(()=>(data.value || []).slice((page.value-1)*size,page.value*size))
watch(pages,n=>{if(page.value>n)page.value=n})
function open(row){go('watch-detail',{id:id.value,name:name.value,shop:row.youpinUserId,shopName:row.shopName || '',start:range.value.start || '',end:range.value.end || ''})}
</script>
<style scoped>.shop{text-align:left;min-height:44px}.shop-name{font-weight:700}.record{gap:6px}</style>
