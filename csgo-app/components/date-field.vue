<template>
  <button class="field-box" :aria-label="label" @click="show"><text>{{display || label}}</text><ui-icon name="chevron" :size="15" /></button>
  <bottom-sheet :open="open" :title="label" @close="open=false">
    <view v-if="mode==='range'" class="stat-grid range"><button v-for="(caption,i) in ['开始日期','结束日期']" :key="i" class="btn btn-secondary" :class="{chosen:which===i}" @click="which=i; useMonth(draft[i])">{{draft[i] || caption}}</button></view>
    <month-grid :year="year" :month="month" :selected="draft[which]" @pick="pick" @shift="shift" />
    <view v-if="mode==='time'" class="row time-row"><form-field v-model="hh" label="时" type="number" :maxlength="2" /><form-field v-model="mm" label="分" type="number" :maxlength="2" /><form-field v-model="ss" label="秒" type="number" :maxlength="2" /></view>
    <text v-if="error" class="error-text">{{error}}</text>
    <template #footer><view class="stat-grid"><button class="btn btn-secondary" @click="clear">{{mode==='range' ? '清除日期' : '取消'}}</button><button class="btn btn-primary" @click="apply">应用</button></view></template>
  </bottom-sheet>
</template>
<script setup>
import { computed, ref } from 'vue'
import { date, time, pad } from '../lib/domain.mjs'
import BottomSheet from './bottom-sheet.vue'
import MonthGrid from './month-grid.vue'
import FormField from './form-field.vue'
import UiIcon from './ui-icon.vue'
const p=defineProps({modelValue:[String,Array],mode:{type:String,default:'date'},label:{type:String,default:'日期'}})
const emit=defineEmits(['update:modelValue'])
const now=new Date(), year=ref(now.getFullYear()), month=ref(now.getMonth()+1), draft=ref([]), which=ref(0), open=ref(false), error=ref(''), hh=ref(''), mm=ref(''), ss=ref('')
const display=computed(() => Array.isArray(p.modelValue) ? p.modelValue.filter(Boolean).join(' 至 ') : p.modelValue)
function useMonth(v) { year.value=Number((v || date()).slice(0,4)); month.value=Number((v || date()).slice(5,7)) }
function show() {
  which.value=0; error.value=''; const parts=String(p.modelValue || '').replace('T',' ').split(' ')
  draft.value=p.mode==='range' ? [p.modelValue?.[0] || '',p.modelValue?.[1] || ''] : [parts[0] || date()]
  ;[hh.value,mm.value,ss.value]=(parts[1] || time()).split(':').map(x => x.slice(0,2)); if (!ss.value) ss.value='00'
  useMonth(draft.value[0]); open.value=true
}
function shift(n) { const d=new Date(year.value,month.value-1+n,1); year.value=d.getFullYear(); month.value=d.getMonth()+1 }
function pick(d) { draft.value[which.value]=d; error.value=''; if (p.mode==='range' && which.value===0 && !draft.value[1]) which.value=1 }
function clear() { if (p.mode==='range') { draft.value=['','']; error.value='' } else open.value=false }
function apply() {
  if (p.mode==='range') { const [a,b]=draft.value; if ((a || b) && (!a || !b || a>b)) {error.value='请选择完整且有效的日期范围';return} emit('update:modelValue',[a,b]) }
  else if (p.mode==='time') { const vals=[hh.value,mm.value,ss.value]; if (vals.some((v,i) => !/^\d{1,2}$/.test(v) || Number(v)>(i===0 ? 23 : 59))) {error.value='请输入有效时间';return} emit('update:modelValue',`${draft.value[0]} ${vals.map(pad).join(':')}`) }
  else emit('update:modelValue',draft.value[0]); open.value=false
}
</script>
<style scoped>.range{margin-bottom:8px}.chosen{border-color:#8abfff}.time-row{margin-top:8px}.time-row :deep(.field){flex:1;min-width:0}</style>
