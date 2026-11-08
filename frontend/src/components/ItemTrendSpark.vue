<template>
  <div ref="el" class="spark"></div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import type { ECharts } from 'echarts'

const props = defineProps<{ closes: number[] }>()
const el = ref<HTMLElement>()
let chart: ECharts | null = null

const render = () => {
  if (!el.value || props.closes.length < 2) {
    chart?.clear()
    return
  }
  if (!chart) {
    chart = echarts.init(el.value)
  }
  chart.setOption({
    animation: false,
    grid: { left: 2, right: 2, top: 4, bottom: 4 },
    xAxis: { type: 'category', show: false, data: props.closes.map((_, index) => index) },
    yAxis: { type: 'value', show: false, scale: true },
    series: [{
      type: 'line',
      data: props.closes,
      showSymbol: false,
      lineStyle: { width: 1.5, color: '#d46b08' }
    }]
  })
}

onMounted(render)
watch(() => props.closes, render)
onBeforeUnmount(() => {
  chart?.dispose()
  chart = null
})
</script>

<style scoped>
.spark {
  width: 120px;
  height: 36px;
}
</style>
