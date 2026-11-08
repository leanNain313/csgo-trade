<template>
  <a-modal
    v-model:open="open"
    :footer="null"
    :width="klineFullscreen ? '100%' : 960"
    :wrap-class-name="klineFullscreen ? 'item-kline-fullscreen' : ''"
    :title="title"
    destroy-on-close
    @cancel="close"
  >
    <div ref="panelRef" class="kline-panel" :class="{ 'is-fullscreen': klineFullscreen }">
      <div class="kline-toolbar">
        <a-radio-group v-model:value="period" button-style="solid" size="small">
          <a-radio-button value="1hour">1小时</a-radio-button>
          <a-radio-button value="4hour">4小时</a-radio-button>
          <a-radio-button value="1day">日K</a-radio-button>
          <a-radio-button value="1week">周K</a-radio-button>
        </a-radio-group>
        <div class="kline-marks">
          <a-checkbox v-model:checked="showMa">均线</a-checkbox>
          <a-checkbox v-model:checked="showBoll">布林线</a-checkbox>
          <a-checkbox v-model:checked="showCd">上一CD</a-checkbox>
        </div>
        <a-button type="text" @click="toggleFullscreen">
          <template #icon>
            <CompressOutlined v-if="klineFullscreen" />
            <ExpandOutlined v-else />
          </template>
          {{ klineFullscreen ? '退出全屏' : '全屏' }}
        </a-button>
      </div>
      <div class="kline-quote" v-if="last">
        <span>{{ lastTimeText }}</span>
        <span>开 {{ formatPrice(last.open) }}</span>
        <span>高 {{ formatPrice(last.high) }}</span>
        <span>低 {{ formatPrice(last.low) }}</span>
        <span>收 {{ formatPrice(last.close) }}</span>
        <span>量 {{ formatVolume(last.volume) }}</span>
      </div>
      <a-spin :spinning="loading">
        <div ref="chartRef" class="kline-chart"></div>
        <a-empty v-if="!loading && !points.length" description="暂无 K 线数据" />
      </a-spin>
    </div>
  </a-modal>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { CompressOutlined, ExpandOutlined } from '@ant-design/icons-vue'
import { dispose, init, registerIndicator, type Chart, type KLineData } from 'klinecharts'
import { getItemKline } from '@/api/itemKline'
import type { BroadMarketKlinePointVO } from '@/types'
import { syncKlineMarks } from '@/utils/klineMarks'
import { formatKlineAxisDate, formatKlineQuoteTime, stampLatestBarNow } from '@/utils/klineTime'

const upColor = '#FF0020'
const downColor = '#0DAB62'

type VolumeBar = { volume: number; open: number; close: number }

registerIndicator<VolumeBar>({
  name: 'ITEM_VOL',
  shortName: '成交量',
  series: 'normal',
  precision: 0,
  minValue: 0,
  shouldFormatBigNumber: true,
  figures: [
    {
      key: 'volume',
      title: '成交量: ',
      type: 'bar',
      baseValue: 0,
      styles: ({ data }) => {
        const current = data.current
        if (!current || current.close === current.open) return { color: '#8c8c8c' }
        return { color: current.close > current.open ? upColor : downColor }
      }
    }
  ],
  calc: dataList => dataList.map(bar => ({
    volume: bar.volume ?? 0,
    open: bar.open,
    close: bar.close
  }))
})

const open = ref(false)
const loading = ref(false)
const period = ref('1day')
const goodId = ref<number>()
const itemName = ref('')
const points = ref<BroadMarketKlinePointVO[]>([])
const klineFullscreen = ref(false)
const showMa = ref(true)
const showBoll = ref(true)
const showCd = ref(true)
const chartRef = ref<HTMLElement>()
const panelRef = ref<HTMLElement>()
let chart: Chart | null = null
let hasMore = false

const title = computed(() => itemName.value || '饰品 K 线')
const last = computed(() => points.value.length ? points.value[points.value.length - 1] : null)
const lastTimeText = computed(() => {
  const point = last.value
  if (!point?.time) return '--'
  return formatKlineQuoteTime(Number(point.time), period.value, true)
})

const formatPrice = (value?: number | null) => value == null ? '-' : Number(value).toFixed(2)

const formatVolume = (value?: number | null) => {
  if (value == null) return '-'
  if (Math.abs(value) >= 10000) return `${(value / 10000).toFixed(2)}万`
  return String(Math.round(value))
}

const chartPeriod = (value: string) => {
  if (value === '1hour') return { span: 1, type: 'hour' as const }
  if (value === '4hour') return { span: 4, type: 'hour' as const }
  if (value === '1week') return { span: 1, type: 'week' as const }
  return { span: 1, type: 'day' as const }
}

const show = (id: number, name: string) => {
  goodId.value = id
  itemName.value = name
  period.value = '1day'
  klineFullscreen.value = false
  open.value = true
  load()
}

const close = () => {
  if (document.fullscreenElement) {
    document.exitFullscreen()
  }
  klineFullscreen.value = false
  open.value = false
}

const toggleFullscreen = async () => {
  const panel = panelRef.value
  if (!panel) return
  if (!document.fullscreenElement) {
    await panel.requestFullscreen()
    klineFullscreen.value = true
  } else {
    await document.exitFullscreen()
    klineFullscreen.value = false
  }
  nextTick(() => chart?.resize())
}

const toBar = (point: BroadMarketKlinePointVO): KLineData => ({
  timestamp: Number(point.time),
  open: Number(point.open),
  high: Number(point.high),
  low: Number(point.low),
  close: Number(point.close),
  volume: point.volume == null ? undefined : Number(point.volume),
  turnover: point.turnover == null ? undefined : Number(point.turnover)
})

const load = async () => {
  if (!goodId.value) return
  loading.value = true
  try {
    const data = await getItemKline(goodId.value, period.value)
    points.value = data.points || []
    hasMore = !!data.hasMore
    await nextTick()
    render()
  } finally {
    loading.value = false
  }
}

const render = () => {
  const el = chartRef.value
  if (!el) return
  if (chart) {
    dispose(chart)
    chart = null
  }
  if (!points.value.length) return
  chart = init(el, {
    locale: 'zh-CN',
    timezone: 'Asia/Shanghai',
    styles: {
      candle: {
        bar: {
          compareRule: 'current_open',
          upColor,
          downColor,
          noChangeColor: '#8c8c8c',
          upBorderColor: upColor,
          downBorderColor: downColor,
          noChangeBorderColor: '#8c8c8c',
          upWickColor: upColor,
          downWickColor: downColor,
          noChangeWickColor: '#8c8c8c'
        }
      }
    }
  })
  if (!chart) return
  const rawBars = points.value.map(toBar)
  const bars = stampLatestBarNow(rawBars, period.value)
  const rawLast = rawBars[rawBars.length - 1]?.timestamp
  const shownLast = bars[bars.length - 1]?.timestamp
  const latestTimestamp = shownLast != null && shownLast !== rawLast ? shownLast : undefined
  chart.setFormatter({
    formatDate: ({ timestamp, type }) => formatKlineAxisDate(timestamp, String(type), period.value, latestTimestamp)
  })
  chart.setSymbol({ ticker: String(goodId.value), pricePrecision: 2, volumePrecision: 0 })
  chart.setPeriod(chartPeriod(period.value))
  chart.setDataLoader({
    getBars: async ({ type, timestamp, callback }) => {
      if (type === 'init') {
        callback(bars, { forward: hasMore })
        return
      }
      if (type === 'forward' && timestamp != null && goodId.value && hasMore) {
        try {
          const older = await getItemKline(goodId.value, period.value, timestamp)
          hasMore = !!older.hasMore
          callback((older.points || []).map(toBar), { forward: hasMore })
          return
        } catch {
          callback([], false)
          return
        }
      }
      callback([], false)
    }
  })
  chart.createIndicator({ name: 'ITEM_VOL' }, false)
  applyMarks()
}

const applyMarks = () => {
  if (!chart || !last.value?.time) return
  syncKlineMarks(chart, {
    ma: showMa.value,
    boll: showBoll.value,
    cd: showCd.value,
    lastTime: Number(last.value.time),
    lastClose: Number(last.value.close)
  })
}

watch(period, () => {
  if (open.value) load()
})

watch([showMa, showBoll, showCd], () => applyMarks())

watch(klineFullscreen, () => nextTick(() => chart?.resize()))

onBeforeUnmount(() => {
  if (chart) dispose(chart)
})

defineExpose({ show })
</script>

<style scoped>
.kline-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
}

.kline-marks {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: auto;
  font-size: 13px;
}

.kline-quote {
  display: flex;
  gap: 12px;
  margin-bottom: 8px;
  color: #595959;
  font-size: 13px;
}

.kline-chart {
  height: 520px;
}

.kline-panel.is-fullscreen,
.kline-panel:fullscreen {
  background: #fff;
  padding: 16px;
}

.kline-panel.is-fullscreen .kline-chart,
.kline-panel:fullscreen .kline-chart {
  height: calc(100vh - 120px);
}
</style>
