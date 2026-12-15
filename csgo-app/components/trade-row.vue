<template><button class="line-row row trade-row" @click="$emit('open',trade)"><view class="trade-icon"><ui-icon :name="trade.transactionType==='BUY' ? 'arrow-down':'arrow-up'"/></view><view class="flex-1"><text class="ellipsis item-name">{{trade.itemName}}</text><text class="quiet">{{trade.transactionType==='BUY' ? '购入':'售卖'}} · {{dateText(trade.transactionTime)}}</text></view><view class="align-right"><text class="num total">{{yuan(trade.price)}}</text><text v-if="trade.profit!=null" class="num block" :class="tone(trade.profit)">{{yuan(trade.profit,true)}}</text></view></button></template>
<script setup>
import UiIcon from './ui-icon.vue'
import {yuan,tone,dateText} from '../lib/domain.mjs'
defineProps({trade:{type:Object,required:true}})
defineEmits(['open'])
</script>
<style scoped>.trade-row{min-height:59px}.trade-icon{background:#233750;border-radius:8px;padding:7px}.item-name,.total{font-weight:700}.trade-row .align-right{max-width:40%;overflow-wrap:anywhere}</style>
