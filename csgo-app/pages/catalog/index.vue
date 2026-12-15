<template>
 <app-shell title="选择系统饰品" fallback="trades">
  <view class="stack"><search-field v-model="query" placeholder="输入中文名或英文 Hash" /><category-field v-model="category" :tree="tree || []" />
  <load-state :error="categoryError" @retry="loadTree" />
  <load-state :loading="loading" :error="error" :empty="!rows.length ? (query.trim() ? '没有符合条件的饰品' : '输入饰品名称开始搜索') : ''" @retry="run" />
  <button v-for="row in rows" :key="row.goodId" class="line-row row catalog-row" @click="choose(row)"><item-thumb :item="row"/><view class="flex-1"><text class="catalog-name">{{row.name}}</text><text class="subtle">{{row.wearLevel || ''}} {{row.marketHashName}}</text></view><text class="ink-blue">选择</text></button>
  </view>
 </app-shell>
</template>
<script setup>
import { ref,watch,onUnmounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import AppShell from '../../components/app-shell.vue'
import SearchField from '../../components/search-field.vue'
import CategoryField from '../../components/category-field.vue'
import ItemThumb from '../../components/item-thumb.vue'
import LoadState from '../../components/load-state.vue'
import { api } from '../../lib/api.js'
import { useLoad } from '../../lib/load.js'
import { ensureSession } from '../../lib/request.js'
import { opener } from '../../lib/nav.js'
import { epoch } from '../../lib/session.js'
import { useOverlayBack } from '../../lib/overlay.js'
const {data:tree,error:categoryError,load:loadTree}=useLoad(()=>api.categories())
const query=ref(''),category=ref(null),rows=ref([]),loading=ref(false),error=ref('')
let timer,seq=0,channel
useOverlayBack()
onLoad(()=>{channel=opener();run()})
watch([query,category],()=>{seq++;clearTimeout(timer);rows.value=[];loading.value=true;error.value='';timer=setTimeout(run,300)})
onUnmounted(()=>{seq++;clearTimeout(timer)})
async function run(){
 const id=++seq,generation=epoch.value;loading.value=true;error.value='';rows.value=[]
 try{if(!await ensureSession())return;const keyword=query.value.trim(),categoryIds=category.value?.id
 if(!keyword)return;const result=await api.suggest(keyword,categoryIds)
 if(id!==seq || generation!==epoch.value)return
 const good=(result || []).filter(row=>Number(row.goodId)>0 && Number(row.status)!==0)
 rows.value=[...new Map(good.map(row=>[row.goodId,row])).values()]
 }catch(e){if(id===seq)error.value=e.message}finally{if(id===seq)loading.value=false}
}
function choose(item){if(!channel || !rows.value.includes(item))return;channel.emit('selected',item);uni.navigateBack()}
</script>
<style scoped>.catalog-row{min-height:55px}.catalog-name{display:block;font-weight:650}.catalog-row .ink-blue{flex-shrink:0}</style>
