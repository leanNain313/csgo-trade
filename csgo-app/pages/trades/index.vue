<template><app-shell title="交易" eyebrow="CS2 / 交易流水" tab-page><view class="stack">
 <view class="glass panel-pad stack"><text class="section-title">登记交易</text><view class="stat-grid"><button class="btn btn-primary" @click="go('trade-form')">单个购入</button><button class="btn btn-secondary" @click="go('trade-form',{mode:'batch'})">批量购入</button></view><button class="btn btn-secondary" @click="go('holdings')">从库存选择售卖</button></view>
 <trade-list v-model="filters" />
</view></app-shell></template>
<script setup>
import {ref} from 'vue'
import AppShell from '../../components/app-shell.vue'
import TradeList from '../../components/trade-list.vue'
import {go} from '../../lib/nav.js'
import {useOverlayBack} from '../../lib/overlay.js'
const filters=ref({})
useOverlayBack()
</script>
