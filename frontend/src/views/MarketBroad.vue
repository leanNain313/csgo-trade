<template>
  <div class="market-page">
    <a-alert
      v-if="statusMessage"
      :message="statusMessage"
      :type="hasStaleData ? 'warning' : 'info'"
      show-icon
      style="margin-bottom: 16px"
    />

    <div class="status-line top-status">
      <span>最后更新：{{ formatDateTime(overview.observedAt) }}</span>
      <span v-for="status in statuses" :key="`${status.source}-${status.period || status.dataset}`" :class="status.stale ? 'stale' : 'healthy'">
        {{ statusLabel(status) }}
      </span>
      <a-button type="primary" :loading="refreshing" :disabled="refreshing" @click="handleRefresh">手动刷新</a-button>
    </div>

    <div class="index-quote-card overview-row">
      <div class="index-quote-main">
        <div class="index-quote-title">
          <span>{{ csqaqIndex.name || '饰品指数' }}</span>
          <a-tooltip title="数据来源：SteamDT 大盘指数">
            <span class="info-dot">i</span>
          </a-tooltip>
        </div>
        <div class="index-quote-row" :class="csqaqTrendClass">
          <span class="index-now">{{ formatIndex(csqaqIndex.now) }}</span>
          <span class="index-chg">{{ formatSigned(csqaqIndex.amplitude) }}</span>
          <span class="index-pct">{{ formatIndexRate(csqaqIndex.now, csqaqIndex.amplitude, csqaqIndex.rate) }}</span>
        </div>
        <div class="index-quote-time">{{ formatDateTime(csqaqIndex.updatedAt) }} 当前时间</div>
      </div>
      <div class="index-quote-side">
        <div class="hl high">
          <span>今日最高</span>
          <strong>{{ formatIndex(csqaqIndex.todayHigh) }}</strong>
        </div>
        <div class="hl low">
          <span>今日最低</span>
          <strong>{{ formatIndex(csqaqIndex.todayLow) }}</strong>
        </div>
      </div>
    </div>

    <div class="metric-panel overview-row">
      <div
        v-for="(metric, index) in overviewMetrics"
        :key="metric.key"
        class="metric-item"
        :class="{ 'with-divider': index === 1 }"
      >
        <div class="metric-head">
          <span class="metric-title">{{ metric.title }}</span>
          <span class="metric-ratio" :class="ratioClass(metric.ratio)">
            环比: {{ ratioArrow(metric.ratio) }} {{ formatRatioDisplay(metric.ratio) }}
          </span>
        </div>
        <div class="metric-value" :class="metric.tone">
          {{ formatWan(metric.value) }} <small>万</small>
        </div>
        <div class="metric-yesterday">昨日 {{ formatWan(metric.yesterday) }}万</div>
      </div>
    </div>

    <div
      ref="klinePanelRef"
      class="kline-panel"
      :class="{ 'is-fullscreen': klineFullscreen }"
    >
      <a-card class="chart-card kline-card">
        <template #title>
          <div class="kline-card-head">
            <div class="card-title-row">
              <span>大盘 K 线</span>
              <div class="card-title-actions">
                <a-radio-group v-model:value="source" button-style="solid">
                  <a-radio-button value="CSQAQ">CSQAQ</a-radio-button>
                  <a-radio-button value="STEAMDT">SteamDT</a-radio-button>
                </a-radio-group>
                <a-radio-group v-model:value="period" button-style="solid">
                  <a-radio-button v-for="item in periods" :key="item.value" :value="item.value">{{ item.label }}</a-radio-button>
                </a-radio-group>
                <a-tooltip :title="klineFullscreen ? '退出全屏' : '全屏显示'">
                  <a-button type="text" class="fullscreen-btn" @click="toggleKlineFullscreen">
                    <template #icon>
                      <CompressOutlined v-if="klineFullscreen" />
                      <ExpandOutlined v-else />
                    </template>
                  </a-button>
                </a-tooltip>
              </div>
            </div>
            <div class="kline-marks">
              <a-checkbox v-model:checked="showMa">均线</a-checkbox>
              <a-checkbox v-model:checked="showBoll">布林线</a-checkbox>
              <a-checkbox v-model:checked="showCd">上一CD</a-checkbox>
            </div>
            <div v-if="adminUser" class="kline-sync-row">
              <a-range-picker v-model:value="syncRange" :allow-clear="false" size="small" />
              <a-button size="small" :loading="syncing" @click="handleSyncRange">SteamDT 区间同步</a-button>
              <a-popover placement="topLeft" trigger="hover">
                <template #content>
                  <div class="kline-sync-tip">
                    按当前 K 线周期与所选日期闭区间，从 SteamDT 拉取并落库，并刷新对应 Redis 冷热缓存；与上方 CSQAQ/SteamDT 展示切换无关。区间较长时可能较慢。
                  </div>
                </template>
                <span class="sync-help-dot" aria-label="区间同步说明">?</span>
              </a-popover>
            </div>
          </div>
        </template>
        <div class="kline-quote">
          <span class="kline-quote-close" :class="quoteTrend">{{ formatPrice(activeQuote.close) }}</span>
          <span :class="quoteTrend">{{ formatSigned(activeQuote.change) }}</span>
          <span :class="quoteTrend">{{ activeQuote.changeText }}</span>
          <span class="kline-quote-meta">{{ activeQuote.timeText }}</span>
          <span class="kline-quote-meta">开 {{ formatPrice(activeQuote.open) }}</span>
          <span class="kline-quote-meta">高 {{ formatPrice(activeQuote.high) }}</span>
          <span class="kline-quote-meta">低 {{ formatPrice(activeQuote.low) }}</span>
          <span class="kline-quote-meta">收 {{ formatPrice(activeQuote.close) }}</span>
          <span class="kline-quote-meta">量 {{ formatCount(activeQuote.volume) }}</span>
          <span class="kline-quote-meta">额 {{ formatAmount(activeQuote.turnover) }}</span>
        </div>
        <a-spin :spinning="loadingKline">
          <div class="kline-stage">
            <div ref="klineChartRef" class="kline-chart"></div>
            <div v-if="!loadingKline && !klineData.length" class="kline-empty">
              <a-empty description="暂无 K 线数据" />
            </div>
          </div>
        </a-spin>
      </a-card>
    </div>

    <a-card title="每日成交额" class="chart-card">
      <a-spin :spinning="loadingTurnover">
        <a-empty v-if="!loadingTurnover && !turnoverData.length" description="暂无成交额数据" />
        <div v-else ref="turnoverChartRef" class="turnover-chart"></div>
      </a-spin>
    </a-card>

  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { message } from 'ant-design-vue'
import { CompressOutlined, ExpandOutlined } from '@ant-design/icons-vue'
import * as echarts from 'echarts'
import type { ECharts } from 'echarts'
import dayjs, { type Dayjs } from 'dayjs'
import { dispose, init, registerIndicator, type Chart, type KLineData } from 'klinecharts'
import {
  getBroadIndex,
  getBroadKline,
  getBroadMarketMeta,
  getBroadMarketTurnover,
  refreshBroadMarket,
  syncBroadKlineRange
} from '@/api/marketBroad'
import type {
  BroadMarketDataStatusVO,
  BroadMarketKlinePointVO,
  BroadMarketOverviewVO,
  BroadMarketTurnoverVO
} from '@/types'
import { useWindowSize } from '@/hooks/useWindowSize'
import { isAdmin } from '@/utils/auth'
import { syncKlineMarks } from '@/utils/klineMarks'
import { formatKlineAxisDate, formatKlineQuoteTime, stampLatestBarNow } from '@/utils/klineTime'

const { isMobile } = useWindowSize()
const csqaqPeriods = [
  { value: '1hour', label: '1H' },
  { value: '4hour', label: '4H' },
  { value: '1day', label: '日K' },
  { value: '7day', label: '7D' }
]
const steamdtPeriods = [
  { value: '1hour', label: '时K' },
  { value: '1day', label: '日K' },
  { value: '1week', label: '周K' }
]
const source = ref<'CSQAQ' | 'STEAMDT'>('STEAMDT')
const periods = computed(() => source.value === 'STEAMDT' ? steamdtPeriods : csqaqPeriods)
const period = ref('1day')
const adminUser = computed(() => isAdmin())
const syncRange = ref<[Dayjs, Dayjs]>([dayjs().subtract(30, 'day'), dayjs()])
const syncing = ref(false)
const overview = reactive<BroadMarketOverviewVO>({})
const statuses = ref<BroadMarketDataStatusVO[]>([])
const klineData = ref<BroadMarketKlinePointVO[]>([])
const turnoverData = ref<BroadMarketTurnoverVO[]>([])
const loadingKline = ref(false)
const loadingTurnover = ref(false)
const refreshing = ref(false)
const statusMessage = ref('')
const klineChartRef = ref<HTMLDivElement>()
const turnoverChartRef = ref<HTMLDivElement>()
const klinePanelRef = ref<HTMLDivElement>()
const klineFullscreen = ref(false)
const showMa = ref(true)
const showBoll = ref(true)
const showCd = ref(true)
const hoverBar = ref<KLineData | null>(null)
/** 未收盘最后一根在图上的时间。0 表示最后一根已收盘，横轴仍只显示日期。 */
const latestBarTs = ref(0)
let klineChart: Chart | null = null
let klineChartKey = ''
let klineInitHasMore = false
let turnoverChart: ECharts | null = null
const KLINE_WINDOW_SIZE = 300
let pollTimer: number | null = null
let cssFullscreenFallback = false

const hasStaleData = computed(() => statuses.value.some(item => item.stale))
const csqaqIndex = computed(() => overview.csqaqIndex || {})
const csqaqTrendClass = computed(() => {
  const amp = Number(csqaqIndex.value.amplitude ?? csqaqIndex.value.rate ?? 0)
  if (amp > 0) return 'up'
  if (amp < 0) return 'down'
  return ''
})

const overviewMetrics = computed(() => [
  {
    key: 'turnover',
    title: '¥ 饰品成交额',
    value: overview.todayTurnover,
    yesterday: overview.yesterdayTurnover,
    ratio: overview.todayTradeAmountRatio,
    tone: 'money'
  },
  {
    key: 'tradeNum',
    title: '饰品成交量',
    value: overview.todayTradeNum,
    yesterday: overview.yesterdayTradeNum,
    ratio: overview.todayTradeVolumeRatio,
    tone: 'count'
  },
  {
    key: 'addValuation',
    title: '¥ 饰品新增额',
    value: overview.todayAddValuation,
    yesterday: overview.yesterdayAddValuation,
    ratio: overview.todayAddAmountRatio,
    tone: 'money'
  },
  {
    key: 'addNum',
    title: '饰品新增量',
    value: overview.todayAddNum,
    yesterday: overview.yesterdayAddNum,
    ratio: overview.todayAddNumRatio,
    tone: 'count'
  }
])

/** 环比：SteamDT 等接口可能是小数比例或已是百分数 */
const toPercent = (ratio?: number) => {
  if (ratio == null || Number.isNaN(ratio)) return null
  return Math.abs(ratio) <= 1 ? ratio * 100 : ratio
}

/**
 * 指数涨跌幅：优先用点数差与昨收推算，避免上游 rate 被二次放大。
 * 昨收 = 现价 - 今日变动点数。
 */
const formatIndexRate = (now?: number | null, amplitude?: number | null, rate?: number | null) => {
  if (now != null && amplitude != null && !Number.isNaN(Number(now)) && !Number.isNaN(Number(amplitude))) {
    const prev = Number(now) - Number(amplitude)
    if (prev !== 0) {
      const pct = (Number(amplitude) / prev) * 100
      return `${pct >= 0 ? '+' : ''}${pct.toFixed(2)}%`
    }
  }
  if (rate == null || Number.isNaN(Number(rate))) return '--'
  // CSQAQ rate 一般为百分数数值（如 -0.22 表示 -0.22%），不再 *100
  const pct = Number(rate)
  return `${pct >= 0 ? '+' : ''}${pct.toFixed(2)}%`
}

const formatRatio = (ratio?: number) => {
  const pct = toPercent(ratio)
  if (pct == null) return '--'
  return `${pct >= 0 ? '+' : ''}${pct.toFixed(2)}%`
}

const formatRatioDisplay = (ratio?: number) => {
  const pct = toPercent(ratio)
  if (pct == null) return '--'
  return `${pct.toFixed(2)}%`
}

const ratioArrow = (ratio?: number) => {
  const pct = toPercent(ratio)
  if (pct == null) return ''
  if (pct > 0) return '↑'
  if (pct < 0) return '↓'
  return ''
}

const ratioClass = (ratio?: number) => {
  const pct = toPercent(ratio)
  if (pct == null) return ''
  if (pct > 0) return 'up'
  if (pct < 0) return 'down'
  return ''
}

const formatWan = (value?: number | null) => {
  if (value == null || Number.isNaN(Number(value))) return '--'
  return (Number(value) / 10000).toLocaleString('zh-CN', {
    minimumFractionDigits: 3,
    maximumFractionDigits: 3
  })
}

const formatIndex = (value?: number) => {
  if (value == null) return '--'
  return Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const formatSigned = (value?: number) => {
  if (value == null) return '--'
  const n = Number(value)
  return `${n >= 0 ? '+' : ''}${n.toFixed(2)}`
}

const formatDateTime = (value?: string) => value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '--'
const formatMoney = (value?: number) => value == null ? '--' : `¥${value.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`
const formatPrice = (value?: number | null) => {
  if (value == null || Number.isNaN(Number(value))) return '--'
  return Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}
const formatCount = (value?: number | null) => {
  if (value == null || Number.isNaN(Number(value))) return '--'
  return Number(value).toLocaleString('zh-CN')
}
const formatAmount = (value?: number | null) => {
  if (value == null || Number.isNaN(Number(value))) return '--'
  return Number(value).toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}
/** 与 K 线成交量图例同一套缩写，避免成交额把十字提示撑满一行。 */
const formatCompact = (value?: number | null) => {
  if (value == null || Number.isNaN(Number(value))) return 'n/a'
  const numeric = Number(value)
  const sign = numeric < 0 ? '-' : ''
  const abs = Math.abs(numeric)
  if (abs >= 1_000_000_000) return `${sign}${+(abs / 1_000_000_000).toFixed(3)}B`
  if (abs >= 1_000_000) return `${sign}${+(abs / 1_000_000).toFixed(3)}M`
  if (abs >= 1_000) return `${sign}${+(abs / 1_000).toFixed(3)}K`
  return `${sign}${abs.toFixed(2)}`
}
const periodName = (value?: string) => {
  const names: Record<string, string> = {
    '1hour': '时K',
    '4hour': '4H',
    '1day': '日K',
    '7day': '7D',
    '1week': '周K'
  }
  return value ? (names[value] || value) : '统计'
}
const statusLabel = (status: BroadMarketDataStatusVO) => {
  const sourceName = status.source === 'CSQAQ' ? 'CSQAQ' : 'SteamDT'
  return `${sourceName} ${periodName(status.period)}: ${status.stale ? '过期' : '正常'}`
}

const loadOverview = async () => {
  try {
    const [data, meta] = await Promise.all([getBroadIndex(), getBroadMarketMeta()])
    Object.assign(overview, data || {})
    statuses.value = meta || []
    statusMessage.value = statuses.value.find(item => item.stale && item.lastError)?.lastError
      || (statuses.value.some(item => item.stale) ? '部分大盘数据尚未成功同步或已过期' : '')
  } catch (error: any) {
    statusMessage.value = error?.message || '加载大盘概览失败'
  }
}

const mergeKlinePoints = (older: BroadMarketKlinePointVO[], current: BroadMarketKlinePointVO[]) => {
  const map = new Map<number, BroadMarketKlinePointVO>()
  for (const point of [...older, ...current]) {
    if (point.time != null) map.set(Number(point.time), point)
  }
  return Array.from(map.values()).sort((a, b) => Number(a.time) - Number(b.time))
}

const disposeKlineChart = () => {
  if (klineChart) {
    dispose(klineChart)
    klineChart = null
    klineChartKey = ''
  }
}

const fetchKlineWindow = (beforeMs?: number) => {
  return getBroadKline(period.value, source.value, undefined, KLINE_WINDOW_SIZE, beforeMs)
}

const loadKline = async () => {
  loadingKline.value = true
  try {
    disposeKlineChart()
    hoverBar.value = null
    const window = await fetchKlineWindow()
    klineInitHasMore = !!window?.hasMore
    klineData.value = window?.points || []
    await nextTick()
    renderKlineChart()
  } catch (error: any) {
    klineData.value = []
    hoverBar.value = null
    disposeKlineChart()
    message.error(error?.message || '加载 K 线失败')
  } finally {
    loadingKline.value = false
  }
}

const handleSyncRange = async () => {
  const [start, end] = syncRange.value || []
  if (!start || !end) {
    message.warning('请选择日期区间')
    return
  }
  syncing.value = true
  try {
    const result = await syncBroadKlineRange(period.value, start.format('YYYY-MM-DD'), end.format('YYYY-MM-DD'))
    message.success(result.message || '已同步该区间')
    if (source.value === 'STEAMDT') {
      await loadKline()
    }
  } catch (error: any) {
    message.error(error?.message || '同步失败')
  } finally {
    syncing.value = false
  }
}

const loadTurnover = async () => {
  loadingTurnover.value = true
  try {
    turnoverData.value = await getBroadMarketTurnover() || []
    await nextTick()
    renderTurnoverChart()
  } catch (error: any) {
    turnoverData.value = []
    message.error(error?.message || '加载成交额失败')
  } finally {
    loadingTurnover.value = false
  }
}

const loadData = async () => {
  await Promise.all([loadOverview(), loadKline(), loadTurnover()])
}

const handleRefresh = async () => {
  refreshing.value = true
  try {
    const result = await refreshBroadMarket()
    statusMessage.value = result.message || ''
    if (!result.summaryOk) message.error(result.message || 'SteamDT 同步失败')
    message.info('请在任务中心查看执行情况')
    await loadData()
  } catch (error: any) {
    message.error(error?.message || '刷新失败')
  } finally {
    refreshing.value = false
  }
}

const upColor = '#FF0020'
const downColor = '#0DAB62'

type TurnoverBar = { turnover: number; open: number; close: number }

/** 副图用成交额柱，涨跌颜色与主图 K 线一致。 */
registerIndicator<TurnoverBar>({
  name: 'TURNOVER',
  shortName: '成交额',
  series: 'normal',
  precision: 2,
  minValue: 0,
  shouldFormatBigNumber: true,
  figures: [
    {
      key: 'turnover',
      title: '成交额: ',
      type: 'bar',
      baseValue: 0,
      styles: ({ data }) => {
        const current = data.current
        if (!current || current.close === current.open) return { color: '#8c8c8c' }
        return { color: current.close > current.open ? upColor : downColor }
      }
    }
  ],
  calc: (dataList) => dataList.map(item => ({
    turnover: Number(item.turnover ?? 0),
    open: item.open,
    close: item.close
  }))
})

const activeQuote = computed(() => {
  const points = klineData.value
  const empty = {
    open: undefined as number | undefined,
    high: undefined as number | undefined,
    low: undefined as number | undefined,
    close: undefined as number | undefined,
    volume: undefined as number | undefined,
    turnover: undefined as number | undefined,
    change: undefined as number | undefined,
    changeText: '--',
    timeText: '--'
  }
  if (!points.length) return empty
  const hoveredTime = hoverBar.value?.timestamp
  let index = points.length - 1
  if (hoveredTime != null) {
    const found = points.findIndex(item => Number(item.time) === hoveredTime)
    if (found >= 0) index = found
  }
  const point = points[index]
  const prevClose = index > 0 ? Number(points[index - 1].close) : Number(point.open)
  const close = Number(point.close)
  const change = close - prevClose
  const pct = prevClose ? (change / prevClose) * 100 : 0
  return {
    open: Number(point.open),
    high: Number(point.high),
    low: Number(point.low),
    close,
    volume: point.volume == null ? undefined : Number(point.volume),
    turnover: point.turnover == null ? undefined : Number(point.turnover),
    change,
    changeText: `${pct >= 0 ? '+' : ''}${pct.toFixed(2)}%`,
    timeText: formatKlineQuoteTime(Number(point.time), period.value, index === points.length - 1)
  }
})

const quoteTrend = computed(() => {
  const change = activeQuote.value.change
  if (change == null || change === 0) return ''
  return change > 0 ? 'up' : 'down'
})

/** 把接口点列转成 KLineChart 要求的毫秒时间戳。 */
const toKlineBars = (points: BroadMarketKlinePointVO[]): KLineData[] => {
  return points.map(point => ({
    timestamp: Number(point.time),
    open: Number(point.open),
    high: Number(point.high),
    low: Number(point.low),
    close: Number(point.close),
    volume: point.volume == null ? undefined : Number(point.volume),
    turnover: point.turnover == null ? undefined : Number(point.turnover)
  }))
}

const chartPeriod = (value: string) => {
  if (value === '1hour') return { span: 1, type: 'hour' as const }
  if (value === '4hour') return { span: 4, type: 'hour' as const }
  if (value === '7day') return { span: 7, type: 'day' as const }
  if (value === '1week') return { span: 1, type: 'week' as const }
  return { span: 1, type: 'day' as const }
}

const onCrosshairChange = (data?: unknown) => {
  const cross = data as { kLineData?: KLineData } | undefined
  hoverBar.value = cross?.kLineData ?? null
}

/** 按开关刷新均线、布林线和上一根 CD 线。 */
const applyKlineMarks = () => {
  if (!klineChart || !klineData.value.length) return
  const last = klineData.value[klineData.value.length - 1]
  syncKlineMarks(klineChart, {
    ma: showMa.value,
    boll: showBoll.value,
    cd: showCd.value,
    lastTime: last.time,
    lastClose: last.close == null ? null : Number(last.close)
  })
}

const renderKlineChart = () => {
  const el = klineChartRef.value
  if (!el) return
  const key = `${source.value}:${period.value}`
  if (!klineChart) {
    klineChart = init(el, {
      locale: 'zh-CN',
      timezone: 'Asia/Shanghai',
      styles: {
        grid: {
          horizontal: { color: 'rgba(0, 0, 0, 0.06)' },
          vertical: { color: 'rgba(0, 0, 0, 0.04)' }
        },
        candle: {
          tooltip: {
            legend: {
              template: (data: { current?: KLineData | null }) => [
                { title: 'time', value: '{time}' },
                { title: 'open', value: '{open}' },
                { title: 'high', value: '{high}' },
                { title: 'low', value: '{low}' },
                { title: 'close', value: '{close}' },
                { title: 'volume', value: '{volume}' },
                { title: 'turnover', value: formatCompact(data.current?.turnover) }
              ]
            }
          },
          bar: {
            compareRule: 'previous_close',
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
    if (!klineChart) return
    klineChart.setFormatter({
      formatDate: ({ timestamp, type }) => formatKlineAxisDate(
        Number(timestamp),
        String(type),
        period.value,
        latestBarTs.value || undefined
      )
    })
    klineChart.setSymbol({ ticker: key, pricePrecision: 2, volumePrecision: 0 })
    klineChart.setPeriod(chartPeriod(period.value))
    klineChart.setDataLoader({
      getBars: async ({ type, timestamp, callback }) => {
        try {
          if (type === 'init') {
            const raw = toKlineBars(klineData.value)
            const bars = stampLatestBarNow(raw, period.value)
            const rawLast = raw[raw.length - 1]?.timestamp
            const shownLast = bars[bars.length - 1]?.timestamp
            latestBarTs.value = shownLast != null && shownLast !== rawLast ? shownLast : 0
            callback(bars, { forward: klineInitHasMore })
            applyKlineMarks()
            return
          }
          if (type === 'forward' && timestamp != null) {
            const window = await fetchKlineWindow(timestamp)
            const older = window?.points || []
            klineData.value = mergeKlinePoints(older, klineData.value)
            callback(toKlineBars(older), { forward: !!window?.hasMore })
            return
          }
          callback([], false)
        } catch {
          callback([], false)
        }
      }
    })
    klineChart.createIndicator({ name: 'TURNOVER' }, false)
    klineChart.setBarSpace(8)
    klineChart.subscribeAction('onCrosshairChange', onCrosshairChange)
    klineChartKey = key
    applyKlineMarks()
    klineChart.scrollToRealTime()
    return
  }
  if (klineChartKey !== key) {
    klineChartKey = key
    klineChart.setSymbol({ ticker: key, pricePrecision: 2, volumePrecision: 0 })
    klineChart.setPeriod(chartPeriod(period.value))
  } else {
    klineChart.resetData()
  }
  applyKlineMarks()
  klineChart.scrollToRealTime()
}

const renderTurnoverChart = () => {
  if (!turnoverChartRef.value) {
    turnoverChart?.dispose()
    turnoverChart = null
    return
  }
  turnoverChart?.dispose()
  turnoverChart = echarts.init(turnoverChartRef.value)
  const data = turnoverData.value
  turnoverChart.setOption({
    animation: false,
    grid: { left: isMobile.value ? '16%' : '9%', right: '4%', top: '10%', bottom: '18%' },
    tooltip: { trigger: 'axis', formatter: (params: any) => `${params[0]?.axisValue}<br/>成交额: ${formatMoney(params[0]?.value)}` },
    xAxis: { type: 'category', data: data.map(item => item.date), axisLabel: { rotate: isMobile.value ? 45 : 0 } },
    yAxis: { type: 'value', axisLabel: { formatter: (value: number) => `${(value / 10000).toFixed(0)}万` } },
    series: [{ type: 'bar', barMaxWidth: 28, data: data.map(item => item.turnover), itemStyle: { color: '#1677ff' } }]
  })
}

const resizeCharts = () => {
  klineChart?.resize()
  turnoverChart?.resize()
}

/** 同步原生全屏状态并在尺寸变化后重绘 K 线 */
const syncKlineFullscreenState = () => {
  const el = klinePanelRef.value
  if (!cssFullscreenFallback) {
    klineFullscreen.value = !!el && document.fullscreenElement === el
  }
  nextTick(() => resizeCharts())
}

const setCssFullscreen = (enabled: boolean) => {
  cssFullscreenFallback = enabled
  klineFullscreen.value = enabled
  document.body.style.overflow = enabled ? 'hidden' : ''
  nextTick(() => resizeCharts())
}

/** 切换 K 线面板全屏；优先 Fullscreen API，失败时用固定定位兜底 */
const toggleKlineFullscreen = async () => {
  const el = klinePanelRef.value
  if (!el) return
  if (cssFullscreenFallback) {
    setCssFullscreen(false)
    return
  }
  try {
    if (document.fullscreenElement === el) {
      await document.exitFullscreen()
      return
    }
    if (document.fullscreenElement) {
      await document.exitFullscreen()
    }
    await el.requestFullscreen()
  } catch {
    setCssFullscreen(!klineFullscreen.value)
  }
}

const onFullscreenKeydown = (event: KeyboardEvent) => {
  if (event.key === 'Escape' && cssFullscreenFallback && klineFullscreen.value) {
    setCssFullscreen(false)
  }
}

watch(source, () => {
  if (!periods.value.some(item => item.value === period.value)) {
    period.value = '1day'
    return
  }
  loadKline()
})
watch(period, () => {
  loadKline()
})
watch([showMa, showBoll, showCd], () => applyKlineMarks())
watch(isMobile, () => nextTick(() => {
  klineChart?.resize()
  renderTurnoverChart()
}))

onMounted(async () => {
  await loadData()
  window.addEventListener('resize', resizeCharts)
  document.addEventListener('fullscreenchange', syncKlineFullscreenState)
  window.addEventListener('keydown', onFullscreenKeydown)
  pollTimer = window.setInterval(() => Promise.all([loadOverview(), loadTurnover()]), 120000)
})

onUnmounted(() => {
  window.removeEventListener('resize', resizeCharts)
  document.removeEventListener('fullscreenchange', syncKlineFullscreenState)
  window.removeEventListener('keydown', onFullscreenKeydown)
  if (cssFullscreenFallback) {
    document.body.style.overflow = ''
  }
  if (document.fullscreenElement === klinePanelRef.value) {
    document.exitFullscreen().catch(() => undefined)
  }
  if (pollTimer) window.clearInterval(pollTimer)
  disposeKlineChart()
  turnoverChart?.dispose()
  turnoverChart = null
})
</script>

<style scoped>
.top-status { margin-bottom: 16px; }
.overview-row { margin-bottom: 16px; }
.index-quote-card {
  display: flex;
  align-items: stretch;
  justify-content: space-between;
  gap: 24px;
  padding: 18px 24px;
  background: #fff;
  border: 1px solid #f0f0f0;
  border-radius: 8px;
}
.index-quote-main { min-width: 0; flex: 1; }
.index-quote-title {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  font-weight: 600;
  color: rgba(0, 0, 0, .88);
  margin-bottom: 8px;
}
.info-dot {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 14px;
  height: 14px;
  border-radius: 50%;
  border: 1px solid rgba(0, 0, 0, .25);
  font-size: 10px;
  line-height: 1;
  color: rgba(0, 0, 0, .45);
  cursor: default;
}
.index-quote-row {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 12px;
  font-weight: 700;
}
.index-quote-row.up { color: #cf1322; }
.index-quote-row.down { color: #389e0d; }
.index-now { font-size: 36px; line-height: 1.15; letter-spacing: 0.02em; }
.index-chg,
.index-pct { font-size: 18px; }
.index-quote-time {
  margin-top: 10px;
  font-size: 12px;
  color: rgba(0, 0, 0, .45);
}
.index-quote-side {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 10px;
  min-width: 140px;
  text-align: right;
}
.hl {
  display: flex;
  align-items: baseline;
  justify-content: flex-end;
  gap: 10px;
  font-size: 13px;
  font-weight: 600;
}
.hl strong { font-size: 16px; font-weight: 700; }
.hl.high { color: #cf1322; }
.hl.low { color: #389e0d; }
.metric-panel {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 0;
  padding: 18px 8px;
  background: #fff;
  border: 1px solid #f0f0f0;
  border-radius: 8px;
}
.metric-item {
  padding: 4px 20px;
  min-width: 0;
}
.metric-item.with-divider {
  border-right: 1px solid #f0f0f0;
}
.metric-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 10px;
}
.metric-title {
  font-size: 14px;
  font-weight: 600;
  color: rgba(0, 0, 0, .88);
  white-space: nowrap;
}
.metric-ratio {
  font-size: 12px;
  color: rgba(0, 0, 0, .45);
  white-space: nowrap;
}
.metric-ratio.up { color: #cf1322; }
.metric-ratio.down { color: #389e0d; }
.metric-value {
  font-size: 28px;
  font-weight: 700;
  line-height: 1.2;
  letter-spacing: 0.02em;
}
.metric-value small {
  font-size: 14px;
  font-weight: 600;
  margin-left: 2px;
}
.metric-value.money { color: #d48806; }
.metric-value.count { color: #1677ff; }
.metric-yesterday {
  margin-top: 8px;
  font-size: 12px;
  color: rgba(0, 0, 0, .45);
}
.chart-card { margin-bottom: 16px; }
.kline-card :deep(.ant-card-head-title) {
  flex: 1;
  min-width: 0;
  padding: 0;
}
.kline-card-head {
  display: flex;
  flex-direction: column;
  gap: 10px;
  width: 100%;
}
.card-title-row { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.kline-marks {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 13px;
}
.card-title-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  justify-content: flex-end;
}
.fullscreen-btn { color: rgba(0, 0, 0, .65); }
.kline-sync-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}
.kline-sync-tip {
  max-width: 280px;
  font-size: 13px;
  line-height: 1.5;
  color: rgba(0, 0, 0, .75);
}
.sync-help-dot {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 16px;
  height: 16px;
  border-radius: 50%;
  border: 1px solid rgba(0, 0, 0, .25);
  font-size: 11px;
  line-height: 1;
  color: rgba(0, 0, 0, .45);
  cursor: help;
  user-select: none;
}
.kline-quote {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 8px 14px;
  margin-bottom: 8px;
  padding-bottom: 8px;
  border-bottom: 1px solid #f0f0f0;
  font-variant-numeric: tabular-nums;
  font-feature-settings: "tnum";
  font-size: 13px;
  color: rgba(0, 0, 0, .72);
}
.kline-quote-close {
  font-size: 22px;
  font-weight: 700;
  letter-spacing: 0.01em;
}
.kline-quote .up { color: #FF0020; }
.kline-quote .down { color: #0DAB62; }
.kline-stage { position: relative; }
.kline-empty {
  position: absolute;
  inset: 0;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, .94);
}
.kline-panel:fullscreen,
.kline-panel.is-fullscreen {
  background: #f5f5f5;
  box-sizing: border-box;
  padding: 16px;
}
.kline-panel.is-fullscreen {
  position: fixed;
  inset: 0;
  z-index: 1000;
  overflow: auto;
}
.kline-panel:fullscreen .kline-card,
.kline-panel.is-fullscreen .kline-card {
  margin-bottom: 0;
  height: 100%;
  display: flex;
  flex-direction: column;
}
.kline-panel:fullscreen .kline-card :deep(.ant-card-body),
.kline-panel.is-fullscreen .kline-card :deep(.ant-card-body) {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}
.kline-panel:fullscreen .kline-card :deep(.ant-spin-nested-loading),
.kline-panel:fullscreen .kline-card :deep(.ant-spin-container),
.kline-panel.is-fullscreen .kline-card :deep(.ant-spin-nested-loading),
.kline-panel.is-fullscreen .kline-card :deep(.ant-spin-container),
.kline-panel:fullscreen .kline-stage,
.kline-panel.is-fullscreen .kline-stage {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}
.kline-chart { height: 560px; }
.kline-panel:fullscreen .kline-chart,
.kline-panel.is-fullscreen .kline-chart {
  flex: 1;
  height: auto;
  min-height: 360px;
}
.turnover-chart { height: 320px; }
.status-line { display: flex; align-items: center; flex-wrap: wrap; gap: 12px; color: rgba(0, 0, 0, .55); font-size: 13px; }
.healthy { color: #389e0d; }
.stale { color: #d46b08; }
@media (max-width: 992px) {
  .metric-panel { grid-template-columns: repeat(2, minmax(0, 1fr)); row-gap: 16px; }
  .metric-item.with-divider { border-right: none; }
  .metric-item:nth-child(odd) { border-right: 1px solid #f0f0f0; }
}
@media (max-width: 768px) {
  .card-title-row,
  .card-title-actions { align-items: flex-start; flex-direction: column; }
  .index-quote-card { flex-direction: column; gap: 16px; }
  .index-quote-side { text-align: left; }
  .hl { justify-content: flex-start; }
  .index-now { font-size: 30px; }
  .metric-panel { grid-template-columns: 1fr; }
  .metric-item,
  .metric-item:nth-child(odd) { border-right: none; border-bottom: 1px solid #f0f0f0; padding-bottom: 14px; }
  .metric-item:last-child { border-bottom: none; }
  .metric-value { font-size: 24px; }
  .kline-sync-row :deep(.ant-picker) { width: 100%; }
  .kline-chart { height: 420px; }
  .turnover-chart { height: 260px; }
}
</style>
