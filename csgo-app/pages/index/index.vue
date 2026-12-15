<template>
<app-shell title="资产工作台" eyebrow="ITEM RECORD / 饰品交易与资产管理" tab-page><view class="stack home-stack">
  <load-state :loading="loading" :error="error" @retry="load" />
  <view v-if="data" class="glass dashboard">
    <image class="dash-art" src="/static/art/dashboard.webp" mode="aspectFill" aria-hidden="true"/><view class="dash-shade" aria-hidden="true"/>
    <view class="dash-content">
      <view class="row between"><text class="kicker">资产总览</text><text class="currency">CNY</text></view>
      <text class="info-label dashboard-caption">目前总金额</text><text class="num hero-number">{{yuan(data.profile.totalAmount)}}</text>
      <view class="stat-grid dash-metrics"><view><text class="info-label">库存估值</text><text class="num stat-value">{{yuan(data.profile.inventoryMarketValue)}}</text></view><view><text class="info-label">近 30 天已实现</text><text class="num stat-value" :class="tone(data.stats.totalProfit)">{{yuan(data.stats.totalProfit,true)}}</text></view></view>
    </view>
  </view>
  <view class="home-section"><text class="section-title">快捷操作</text><text class="quiet">交易与持仓</text></view>
  <view class="shortcut-grid">
    <button class="shortcut quick-buy" @click="go('trade-form')"><ui-icon name="plus" :size="24"/><text>单个购入</text></button>
    <button class="shortcut quick-batch" @click="go('trade-form',{mode:'batch'})"><ui-icon name="trades" :size="24"/><text>批量购入</text></button>
    <button class="shortcut quick-stock" @click="tab('inventory')"><ui-icon name="inventory-on" :size="24"/><text>查看库存</text></button>
    <button class="shortcut quick-stats" @click="go('statistics')"><ui-icon name="chart" :size="24"/><text>完整统计</text></button>
  </view>
  <view v-if="data?.stats?.profitChart?.length" class="home-chart"><report-chart title="近 30 天利润流水" :values="data.stats.profitChart" /></view>
  <view class="home-section"><text class="section-title">近期流水</text><button class="ghost" @click="tab('trades')">全部流水 ›</button></view>
  <view v-if="data?.trades?.length" class="panel panel-pad activity"><trade-row v-for="trade in data.trades" :key="trade.id" :trade="trade" @open="row=>openWith('trade-detail','record',row)" /></view>
  <empty-state v-if="data && !data.trades.length" title="还没有交易流水" message="登记购入或售卖后，可在这里查看。" icon="trades" />
</view></app-shell>
</template>
<script setup>
import AppShell from '../../components/app-shell.vue'
import ReportChart from '../../components/report-chart.vue'
import UiIcon from '../../components/ui-icon.vue'
import TradeRow from '../../components/trade-row.vue'
import LoadState from '../../components/load-state.vue'
import EmptyState from '../../components/empty-state.vue'
import {api} from '../../lib/api.js'
import {useLoad} from '../../lib/load.js'
import {yuan,tone,date} from '../../lib/domain.mjs'
import {useOverlayBack} from '../../lib/overlay.js'
import {go,openWith,tab} from '../../lib/nav.js'
useOverlayBack()
const {data,loading,error,load}=useLoad(async()=>{const today=new Date(),first=new Date(today);first.setDate(first.getDate()-29);const [profile,stats,trades]=await Promise.all([api.profile(),api.statistics({startDate:date(first),endDate:date(today)}),api.trades({current:1,size:4})]);return {profile,stats,trades:trades.records || []}})
</script>
<style scoped>
.home-stack { gap:12px; }
.dashboard { position:relative; overflow:hidden; background:#252d35; }
.dash-art,.dash-shade { position:absolute; inset:0; width:100%; height:100%; }
.dash-art { opacity:.8; }.dash-shade { background-image:linear-gradient(90deg,#181e24b8,transparent 95%),linear-gradient(0deg,#181c25 1%,transparent 63%); }
.dash-content { position:relative; padding:15px 16px 13px; }
.dashboard-caption { margin-top:15px; }.currency { color:#b9e9ec; border:1px solid #91dae04c; border-radius:5px; padding:2px 6px; font-size:10px; letter-spacing:.11em; }
.hero-number { display:block; font-size:clamp(32px,10vw,47px); font-weight:750; line-height:1.08; letter-spacing:-.035em; overflow-wrap:anywhere; }
.dash-metrics { margin-top:13px; padding-top:10px; border-top:1px solid #bde8ed34; }
.dash-metrics .stat-value { font-size:17px; }
.home-section { display:flex; align-items:center; justify-content:space-between; min-height:30px; margin-top:4px; }
.home-section .section-title { color:#a0e5ef; }.home-section .ghost { min-height:30px; }
.shortcut-grid { display:grid; grid-template-columns:repeat(4,minmax(0,1fr)); gap:7px; }
.shortcut { min-height:76px; display:flex; flex-direction:column; justify-content:center; align-items:center; gap:8px; padding:8px 2px; border-radius:12px; border:1px solid var(--line); color:#dfe8ed; font-weight:650; font-size:11px; background-color:#20232c; }
.quick-buy { background-image:radial-gradient(ellipse at 50% 12%,#4b4162,transparent 83%); }
.quick-batch { background-image:radial-gradient(ellipse at 50% 12%,#57503d,transparent 83%); }
.quick-stock { background-image:radial-gradient(ellipse at 50% 12%,#365253,transparent 83%); }
.quick-stats { background-image:radial-gradient(ellipse at 50% 12%,#523b48,transparent 83%); }
.activity { padding:2px 11px; }.activity :deep(.trade-row:last-child) { border-bottom:0; }
</style>
