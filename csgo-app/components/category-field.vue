<template>
  <button class="category-trigger" aria-label="选择分类" :aria-expanded="open" @click="show">
    <view class="filter-glyph" aria-hidden="true"><view/><view/><view/></view>
    <text class="ellipsis">{{ modelValue?.name || label }}</text>
    <ui-icon name="chevron" :size="13" />
  </button>
  <view v-if="open" class="category-layer" @touchmove.stop>
    <button class="drawer-mask" aria-label="关闭分类" @click="close" />
    <view class="category-drawer" role="dialog" aria-modal="true" aria-label="筛选分类">
      <view class="drawer-head">
        <button class="drawer-back" aria-label="取消分类筛选" @click="close"><ui-icon name="back" :size="22" /></button>
        <text>筛选</text><text class="drawer-tag">饰品分类</text>
      </view>
      <view class="drawer-body">
        <scroll-view scroll-y class="drawer-options" :scroll-top="scrollTop" @scroll="scrolled=$event.detail.scrollTop">
          <view class="drawer-inner">
            <text class="drawer-caption">{{ section?.name || '全部分类' }}</text>
            <text class="drawer-hint">{{ section ? '选择具体分类，或查看整个分类' : '选择分类以查看下级选项' }}</text>
            <view class="option-grid">
              <button v-if="!section" class="category-chip" :class="{ chosen: !draft }" :aria-pressed="!draft" @click="draft=null">
                <text>不限</text><text v-if="counts?.all != null" class="chip-count">{{counts.all}}</text>
              </button>
              <button v-if="section" class="category-chip" :class="{ chosen: draft?.id===section.id }" :aria-pressed="draft?.id===section.id" @click="draft=section">
                <text>不限子类</text><text v-if="counts?.[section.id] != null" class="chip-count">{{counts[section.id]}}</text>
              </button>
              <button v-for="node in choices" :key="node.id" class="category-chip" :class="{ chosen: draft?.id===node.id }" :aria-pressed="draft?.id===node.id" @click="draft=node">
                <text>{{node.name}}</text><text v-if="counts?.[node.id] != null" class="chip-count">{{counts[node.id]}}</text>
              </button>
              <button v-if="other && !section" class="category-chip" :class="{ chosen: draft?.id==='other' }" :aria-pressed="draft?.id==='other'" @click="draft=otherNode">
                <text>其他</text><text v-if="counts?.other != null" class="chip-count">{{counts.other}}</text>
              </button>
            </view>
          </view>
        </scroll-view>
        <scroll-view scroll-y class="drawer-rail">
          <button class="rail-option" :class="{ active: sectionId==null }" :aria-pressed="sectionId==null" @click="browse(null)">全部</button>
          <button v-for="node in tree" :key="node.id" class="rail-option" :class="{ active: sectionId===node.id }" :aria-pressed="sectionId===node.id" @click="browse(node.id)">{{node.name}}</button>
        </scroll-view>
      </view>
      <view class="drawer-footer">
        <text v-if="draft" class="selection-summary">已选 · {{draft.name}}</text>
        <view class="stat-grid"><button class="btn btn-secondary" @click="reset">重置</button><button class="btn btn-primary" @click="apply">确定</button></view>
      </view>
    </view>
  </view>
</template>
<script setup>
import { computed, nextTick, onUnmounted, ref, watch } from 'vue'
import UiIcon from './ui-icon.vue'
import { registerOverlay } from '../lib/overlay.js'
const props=defineProps({modelValue:Object,tree:{type:Array,default:()=>[]},counts:Object,other:Boolean,label:{type:String,default:'全部分类'}})
const emit=defineEmits(['update:modelValue'])
const open=ref(false),draft=ref(null),sectionId=ref(null),scrollTop=ref(0)
const otherNode={id:'other',name:'其他'}
let unregister, scrolled=0
const descend=nodes=>nodes.flatMap(node=>[node,...descend(node.children || [])])
const section=computed(()=>props.tree.find(node=>node.id===sectionId.value))
const choices=computed(()=>section.value ? descend(section.value.children || []):props.tree)
function browse(id) { sectionId.value=id; scrollTop.value=scrolled; nextTick(()=>{scrollTop.value=0}) }
function show() {
  draft.value=props.modelValue || null
  sectionId.value=props.tree.find(node=>descend([node]).some(child=>child.id===draft.value?.id))?.id ?? null
  scrolled=0;scrollTop.value=0;open.value=true
}
function close(){open.value=false}
function reset(){draft.value=null;browse(null)}
function apply(){emit('update:modelValue',draft.value);close()}
watch(open,value=>{unregister?.();unregister=value ? registerOverlay(close):undefined},{flush:'sync'})
onUnmounted(()=>unregister?.())
</script>
<style scoped>
.category-trigger { height:46px; padding:0 10px; max-width:100%; border-radius:24px; border:1px solid var(--line); background:#242932; display:flex; align-items:center; justify-content:center; gap:7px; color:var(--ink); font-size:12px; white-space:nowrap; }
.filter-glyph { width:15px; display:flex; align-items:center; flex-direction:column; gap:3px; flex-shrink:0; color:var(--blue); }
.filter-glyph view { height:1.5px; width:100%; border-radius:2px; background:currentColor; }
.filter-glyph view:nth-child(2) { width:70%; }.filter-glyph view:nth-child(3) { width:36%; }
.category-layer { position:fixed; inset:0; display:flex; justify-content:flex-end; z-index:4100; }
.drawer-mask { position:absolute; inset:0; width:100%; height:100%; background:#07090db5; }
.category-drawer { position:relative; display:flex; flex-direction:column; width:calc(100% - 28px); max-width:540px; background:#181b22; border-left:1px solid #3a414c; padding-top:var(--status-bar-height,0px); border-radius:22px 0 0 22px; overflow:hidden; box-shadow:-14px 0 42px #07090d80; }
.drawer-head { position:relative; display:flex; justify-content:center; align-items:center; min-height:64px; font-size:19px; font-weight:700; }
.drawer-back { position:absolute; left:8px; width:44px; height:44px; display:flex; justify-content:center; align-items:center; }
.drawer-tag { position:absolute; right:14px; font-size:10px; color:var(--quiet); font-weight:500; }
.drawer-body { flex:1; min-height:0; display:flex; }
.drawer-options { flex:1; width:0; height:100%; min-height:0; }
.drawer-inner { padding:12px 12px 22px; }
.drawer-caption { display:block; font-weight:700; font-size:16px; }
.drawer-hint { display:block; margin:4px 0 14px; font-size:11px; color:var(--quiet); }
.drawer-rail { width:24%; max-width:110px; min-width:64px; height:100%; background:#22262f; border-left:1px solid #ffffff08; }
.rail-option { width:100%; min-height:48px; padding:6px 5px; border-left:2px solid transparent; font-size:12px; color:var(--muted); white-space:normal; overflow-wrap:anywhere; }
.rail-option.active { border-left-color:var(--blue); background:#181b22; color:var(--blue); font-weight:700; }
.option-grid { display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); gap:8px; }
.category-chip { min-height:40px; width:100%; padding:5px 4px; display:flex; align-items:center; justify-content:center; flex-wrap:wrap; gap:3px 5px; border:1px solid #3a414c; border-radius:9px; color:var(--muted); text-align:center; font-size:12px; line-height:1.25; white-space:normal; overflow-wrap:anywhere; }
.category-chip.chosen { color:#a4edf2; background:#77e1ed18; border-color:#73d5e2; }
.chip-count { color:var(--quiet); font-size:10px; font-variant-numeric:tabular-nums; }
.drawer-footer { position:relative; padding:10px 12px 12px; padding-bottom:calc(12px + env(safe-area-inset-bottom)); border-top:1px solid var(--line); }
.selection-summary { display:block; padding:0 0 7px 2px; color:var(--blue); font-size:11px; }
</style>
