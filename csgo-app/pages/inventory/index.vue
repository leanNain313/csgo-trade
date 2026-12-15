<template><app-shell title="库存" eyebrow="CS2 / 持仓管理" tab-page><view class="stack">
 <view class="row inventory-search"><search-field v-model="draftName" @update:model-value="name=$event.trim()" /><category-field v-model="category" :tree="categories || []" :counts="counts" label="分类" other /></view>
 <view v-if="data" class="glass stock-overview">
   <view class="row between"><text class="kicker">持仓概览</text><button class="ghost refresh-quote" :disabled="refreshing || cooling" @click="refresh"><ui-icon name="reset" :size="14"/>{{refreshing ? '刷新中…' : cooling ? '请稍候…' : '刷新市价'}}</button></view>
   <text class="info-label">{{metrics[0].label}}</text><text class="num stock-total">{{metrics[0].value}}</text>
   <view class="stock-metrics"><view v-for="x in metrics.slice(1)" :key="x.label"><text class="info-label">{{x.label}}</text><text class="stat-value num" :class="x.tone">{{x.value}}</text></view></view>
   <text class="quiet">报价更新 · {{dateText(lastPrice)}}</text>
 </view>
 <button v-if="draftName || category" class="ghost clear-filter" @click="reset">清除筛选</button>
 <load-state :error="categoryError" @retry="loadCategories" />
 <text v-if="actionError" class="error-text">{{actionError}}</text>
 <view v-if="filtered.length" class="row between list-head"><text>{{filtered.length}} 组 · 已选 {{selected.size}} 件</text><button class="ghost" @click="selectAll">{{allSelected ? '取消全选':'全选结果'}}</button></view>
 <view v-if="selected.size" class="secondary-actions"><button class="btn btn-secondary" @click="selected.clear()">清空选择</button><button class="btn btn-primary" @click="sellSelected">售卖 {{selected.size}} 件</button></view>
 <load-state :loading="loading" :error="error" :empty="!filtered.length ? '暂无符合条件的库存' : ''" @retry="load" />
 <view v-if="filtered.length" class="stock-grid">
  <view v-for="g in filtered" :key="groupsKey(g)" class="panel stock-group">
    <button class="stock-detail" aria-label="查看库存分组" @click="detail(g)">
      <view class="stock-art"><item-thumb :item="g" wide /><text class="wear-tag">{{g.wearLevel || '磨损未记录'}}</text></view>
      <view class="stock-copy"><text class="stock-price num" :class="{ unpriced:g.currentPrice==null }">{{g.currentPrice==null ? '无市价':yuan(g.currentPrice)}}</text><text class="stock-name">{{g.itemName}}</text><text class="quiet block">{{g.count}} 件 · {{cooldownLabel(g.items || [])}}</text></view>
    </button>
    <view class="stock-quote"><view><text class="quiet">均价</text><text class="num block">{{yuan(g.avgPurchasePrice)}}</text></view><view><text class="quiet">浮动盈亏</text><text class="num block" :class="tone(g.totalUnrealizedPnl)">{{yuan(g.totalUnrealizedPnl,true)}}</text></view></view>
    <view class="row between stock-actions"><button class="ghost" :aria-pressed="groupSelected(g)" @click="selectGroup(g,!groupSelected(g))">{{groupSelected(g) ? '✓ 已选' : '＋ 勾选'}}</button><button class="ghost" @click="detail(g)">查看详情 ›</button></view>
  </view>
 </view>
</view></app-shell></template>
<script setup>
import {computed,ref,onUnmounted,watch} from 'vue'
import AppShell from '../../components/app-shell.vue'
import UiIcon from '../../components/ui-icon.vue'
import ItemThumb from '../../components/item-thumb.vue'
import SearchField from '../../components/search-field.vue'
import CategoryField from '../../components/category-field.vue'
import LoadState from '../../components/load-state.vue'
import {api} from '../../lib/api.js'
import {useLoad} from '../../lib/load.js'
import {last,groupsKey,categoryMatch,countCategories,inventorySummary,cooldownLabel,yuan,tone,rate,dateText} from '../../lib/domain.mjs'
import {go,openWith} from '../../lib/nav.js'
import {ensureSession} from '../../lib/request.js'
import {useOverlayBack} from '../../lib/overlay.js'
const {data,loading,error,load}=useLoad(()=>api.groups()),{data:categories,error:categoryError,load:loadCategories}=useLoad(()=>api.categories())
const category=ref(null),draftName=ref(''),name=ref(''),selected=ref(new Set()),refreshing=ref(false),cooling=ref(false),actionError=ref(''),refreshTime=ref('');let timer
useOverlayBack();onUnmounted(()=>clearTimeout(timer))
const groups=computed(()=>data.value || []),counts=computed(()=>countCategories(groups.value,categories.value || [],g=>g.count || 0))
const filtered=computed(()=>groups.value.filter(g=>categoryMatch(g,category.value) && `${g.itemName} ${g.marketHashName || ''}`.toLowerCase().includes(name.value.toLowerCase())))
const summary=computed(()=>inventorySummary(filtered.value)),lastPrice=computed(()=>refreshTime.value || last(groups.value.map(g=>g.priceUpdatedAt).filter(Boolean).sort()))
const metrics=computed(()=>{const s=summary.value;return [{label:'库存总值',value:s.pricedCount || !s.itemCount ? yuan(s.totalMarketValue):'无市价'},{label:'库存成本',value:yuan(s.totalCost)},{label:'浮动盈亏',value:yuan(s.totalPnl,true),tone:tone(s.totalPnl)},{label:'持仓 / 盈亏率',value:`${s.itemCount} 件 · ${rate(s.pnlRate)}`}]})
const allSelected=computed(()=>filtered.value.length>0 && filtered.value.every(groupSelected))
watch(data,()=>{const live=new Set(groups.value.flatMap(g=>g.items || []).map(i=>i.id));selected.value=new Set([...selected.value].filter(id=>live.has(id)))})
function reset(){name.value='';draftName.value='';category.value=null}
function detail(group){go('item',{key:groupsKey(group)})}
function groupSelected(g){return !!g.items?.length && g.items.every(i=>selected.value.has(i.id))}
function selectGroup(g,yes){(g.items || []).forEach(item=>{if(yes)selected.value.add(item.id);else selected.value.delete(item.id)})}
function selectAll(){const yes=!allSelected.value;filtered.value.forEach(g=>selectGroup(g,yes))}
function sellSelected(){openWith('sell','items',groups.value.flatMap(g=>g.items || []).filter(i=>selected.value.has(i.id)))}
async function refresh(){if(refreshing.value||cooling.value)return;refreshing.value=true;cooling.value=true;actionError.value='';timer=setTimeout(()=>cooling.value=false,5000)
 try{if(!await ensureSession())return;const result=await api.refreshPrice();if(result?.priceUpdatedAt)refreshTime.value=result.priceUpdatedAt;if(result?.groups)data.value=result.groups;else await load()}catch(e){actionError.value=e.message}finally{refreshing.value=false}}
</script>
<style scoped>
.inventory-search { align-items:center; }.inventory-search :deep(.category-trigger) { max-width:40%; }
.stock-overview { padding:13px; }
.refresh-quote { min-height:28px; font-size:11px; }
.stock-total { display:block; font-size:32px; font-weight:750; line-height:1.12; overflow-wrap:anywhere; }
.stock-metrics { display:grid; grid-template-columns:repeat(3,minmax(0,1fr)); gap:7px; padding:10px 0; margin:10px 0 4px; border-top:1px solid var(--line); }
.stock-metrics .stat-value { font-size:14px; }.stock-metrics .info-label { font-size:11px; }
.clear-filter { align-self:flex-start; min-height:23px; }
.stock-grid { display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); gap:10px; }
.stock-group { min-width:0; overflow:hidden; }.stock-detail { width:100%; display:block; text-align:left; }
.stock-art { position:relative; }.stock-art :deep(.thumb) { height:97px; border:0; border-bottom:1px solid var(--line); border-radius:0; background-image:radial-gradient(ellipse at 64% 38%,#4c364a,#212733 62%,#1c2028 100%); }
.stock-group:nth-child(3n + 2) .stock-art :deep(.thumb) { background-image:radial-gradient(ellipse at 62% 37%,#3d514c,#232f35 65%,#1c2028 100%); }
.wear-tag { position:absolute; top:7px; left:7px; font-size:10px; color:#f3bd97; padding:2px 6px; border-radius:9px; background:#624937ad; }
.stock-copy { padding:8px 9px 5px; }.stock-price { display:block; color:#ffab89; font-size:17px; font-weight:750; overflow-wrap:anywhere; }.stock-price.unpriced { color:var(--quiet); font-size:13px; }
.stock-name { display:block; margin:3px 0; font-size:13px; font-weight:700; overflow:hidden; text-overflow:ellipsis; white-space:nowrap; }
.stock-quote { margin:2px 9px 0; padding-top:5px; border-top:1px solid var(--line); display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); gap:3px; font-size:12px; overflow-wrap:anywhere; }.stock-quote .quiet { font-size:10px; }
.stock-actions { gap:3px; padding:0 8px; }.stock-actions .ghost { min-height:38px; white-space:nowrap; font-size:11px; }
</style>
