<template>
  <view class="thumb" :class="[item?.rarity, { wide }]">
    <image v-if="item?.imageUrl && !broken" class="art" :src="item.imageUrl" mode="aspectFit" @error="broken = true" />
    <ui-icon v-else name="inventory" :size="wide ? 44 : 22" />
  </view>
</template>
<script setup>
import { ref, watch } from 'vue'
import UiIcon from './ui-icon.vue'
const props = defineProps({ item: Object, wide: Boolean })
const broken = ref(false)
watch(() => props.item?.imageUrl, () => { broken.value = false })
</script>
<style scoped>
.thumb { width:66px; height:43px; flex-shrink:0; display:flex; align-items:center; justify-content:center; overflow:hidden; border:1px solid #48515d; border-bottom-color:#577680; border-radius:6px; background:radial-gradient(ellipse at center,#394653,#202631 73%); }
.thumb.covert { border-bottom-color:#b0657a; background:radial-gradient(ellipse at center,#494459,#252b3b 71%); }
.thumb.rare { border-bottom-color:#b89c66; background:radial-gradient(ellipse at center,#4b4949,#2c2933 71%); }
.thumb.restricted { border-bottom-color:#9b7cce; }
.thumb.classified { border-bottom-color:#bf83bb; }
.thumb.industrial { border-bottom-color:#6a9bc6; }
.art { width:100%; height:100%; }
.wide { width:100%; height:138px; border-radius:9px; background-image:repeating-linear-gradient(90deg,transparent 0 23px,rgba(155,185,226,.085) 24px),radial-gradient(ellipse at center,#384d65,#202d3e 74%); }
.wide .art { max-width:255px; }
</style>
