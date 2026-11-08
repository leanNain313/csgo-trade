<template>
  <section id="market" ref="sectionRef" class="landing-section">
    <div class="landing-wrap">
      <header class="landing-head" data-reveal>
        <p class="landing-kicker">行情</p>
        <h2 class="landing-title">让市场变化，清晰可见</h2>
        <p class="landing-lead">{{ lead }}</p>
      </header>
      <div class="quote" data-reveal>
        <template v-if="loading && !hasQuote">
          <p class="quote-state">正在读取大盘快照</p>
        </template>
        <template v-else-if="!hasQuote">
          <p class="quote-state">{{ failed ? '大盘快照暂时没有取到。' : '暂无指数快照。' }}下方图表会标明是演示还是已读到的记录。</p>
        </template>
        <template v-else>
          <div>
            <p class="quote-name">{{ quote.name }}</p>
            <p class="quote-now" :class="changeClass">
              <strong>{{ formatIndex(quote.now) }}</strong>
              <span>{{ changeText }}</span>
            </p>
            <p class="quote-meta">来源 SteamDT · 更新于 {{ formatTime(quote.updated) }} · 指数单位：点 · 成交额单位：万元 · 成交量单位：笔</p>
          </div>
          <dl class="quote-stats">
            <div>
              <dt>今日最高</dt>
              <dd>{{ formatIndex(quote.high) }}</dd>
            </div>
            <div>
              <dt>今日最低</dt>
              <dd>{{ formatIndex(quote.low) }}</dd>
            </div>
            <div>
              <dt>今日成交额</dt>
              <dd>{{ formatWan(quote.turnover) }} 万</dd>
            </div>
            <div>
              <dt>今日成交量</dt>
              <dd>{{ formatCount(quote.tradeNum) }}</dd>
            </div>
          </dl>
        </template>
      </div>
      <div class="chart-grid" data-reveal>
        <article class="chart-panel chart-panel-wide">
          <div class="chart-head">
            <h3>指数走势</h3>
            <p>{{ trendCaption }}</p>
          </div>
          <div ref="trendRef" class="chart-box" role="img" :aria-label="trendCaption"></div>
        </article>
        <article class="chart-panel">
          <div class="chart-head">
            <h3>成交额与成交量</h3>
            <p>{{ flowCaption }}</p>
          </div>
          <div ref="flowRef" class="chart-box" role="img" :aria-label="flowCaption"></div>
        </article>
        <article class="chart-panel">
          <div class="chart-head">
            <h3>饰品价格 K 线</h3>
            <p>{{ candleCaption }}</p>
          </div>
          <div ref="candleRef" class="chart-box" role="img" :aria-label="candleCaption"></div>
        </article>
      </div>
      <p v-if="chartError" class="chart-fallback">图表没有加载成功。上方的来源说明仍然有效。</p>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import dayjs from 'dayjs'
import type { ECharts } from 'echarts'
import type { BroadMarketOverviewVO } from '@/types'
import type { LandingFlowPoint, LandingSeriesMode, LandingTrendPoint } from '@/composables/useLandingMarket'

const props = defineProps<{
  loading: boolean
  failed: boolean
  overview: BroadMarketOverviewVO | null
  trend: LandingTrendPoint[]
  trendMode: LandingSeriesMode
  flow: LandingFlowPoint[]
  flowMode: LandingSeriesMode
}>()

type EChartsModule = typeof import('echarts')
type TipItem = { dataIndex?: number; seriesName?: string; data?: number | number[] | null }

const sectionRef = ref<HTMLElement | null>(null)
const trendRef = ref<HTMLElement | null>(null)
const flowRef = ref<HTMLElement | null>(null)
const candleRef = ref<HTMLElement | null>(null)
const chartError = ref(false)
const candleCaption = '示例饰品 · 演示 K 线 · 不对应任何真实饰品 · 单位：元'
let echartsApi: EChartsModule | null = null
let trendChart: ECharts | null = null
let flowChart: ECharts | null = null
let candleChart: ECharts | null = null
let sectionObserver: IntersectionObserver | null = null
let resizeObserver: ResizeObserver | null = null
let disposed = false
let reduceMotion = false

const candles = (() => {
  const start = dayjs().subtract(35, 'day')
  let price = 146
  return Array.from({ length: 36 }, (_, index) => {
    const open = price
    const delta = Math.sin(index / 2.6) * 5.2 + Math.cos(index / 5.4) * 2.1
    const close = Math.round((open + delta) * 100) / 100
    const high = Math.round((Math.max(open, close) + 1.8 + (index % 4) * 0.25) * 100) / 100
    const low = Math.round((Math.min(open, close) - 1.6 - (index % 3) * 0.2) * 100) / 100
    price = close
    return {
      date: start.add(index, 'day').format('YYYY-MM-DD'),
      open: Math.round(open * 100) / 100,
      close,
      high,
      low
    }
  })
})()

const quote = computed(() => {
  const overview = props.overview
  const index = overview?.csqaqIndex
  return {
    name: index?.name || '饰品指数',
    now: index?.now ?? overview?.broadMarketIndex ?? null,
    amplitude: index?.amplitude ?? overview?.diffYesterday ?? null,
    rate: index?.rate ?? null,
    high: index?.todayHigh ?? null,
    low: index?.todayLow ?? null,
    updated: index?.updatedAt || overview?.observedAt || '',
    turnover: overview?.todayTurnover ?? null,
    tradeNum: overview?.todayTradeNum ?? null
  }
})
const hasQuote = computed(() => quote.value.now != null || quote.value.turnover != null)
const changeClass = computed(() => {
  const amplitude = Number(quote.value.amplitude)
  if (!Number.isFinite(amplitude) || amplitude === 0) return ''
  return amplitude > 0 ? 'is-up' : 'is-down'
})
const lead = computed(() => {
  if (props.trendMode === 'live' || props.flowMode === 'live') {
    return '上方数字来自 SteamDT 大盘快照。已登录时，走势图只画出本次接口实际返回的 SteamDT 或 CSQAQ 日 K，成交图来自平台保存的 SteamDT 每日成交额。'
  }
  return '上方数字在接口可用时是 SteamDT 大盘快照。未登录或记录不可用时，指数走势和成交图使用演示数据；饰品 K 线始终是示例，不是某件真实饰品。'
})
const trendCaption = computed(() => {
  if (props.trendMode === 'demo') return '演示数据 · 不是实时指数 · 单位：点'
  const names = [
    props.trend.some((item) => item.steam != null) ? 'SteamDT' : '',
    props.trend.some((item) => item.csqaq != null) ? 'CSQAQ' : ''
  ].filter(Boolean)
  const end = props.trend[props.trend.length - 1]?.date || '--'
  return `来源 ${names.join('、') || '大盘日 K'} · 截至 ${end} · 单位：点`
})
const flowCaption = computed(() => {
  if (props.flowMode === 'demo') return '演示数据 · 不是实时成交 · 成交额单位：万元 · 成交量单位：笔'
  const start = props.flow[0]?.date || '--'
  const end = props.flow[props.flow.length - 1]?.date || '--'
  return `来源 SteamDT 每日成交额 · ${start} 至 ${end} · 成交额单位：万元 · 成交量单位：笔`
})
const changeText = computed(() => {
  const amplitude = formatSigned(quote.value.amplitude)
  const rate = formatIndexRate(quote.value.now, quote.value.amplitude, quote.value.rate)
  if (amplitude === '--' && rate === '--') return '--'
  return `${amplitude} ${rate}`.trim()
})

const formatIndex = (value?: number | null) => {
  if (value == null || Number.isNaN(Number(value))) return '--'
  return Number(value).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}
const formatSigned = (value?: number | null) => {
  if (value == null || Number.isNaN(Number(value))) return '--'
  const number = Number(value)
  return `${number >= 0 ? '+' : ''}${number.toFixed(2)}`
}
const formatIndexRate = (now?: number | null, amplitude?: number | null, rate?: number | null) => {
  if (now != null && amplitude != null && !Number.isNaN(Number(now)) && !Number.isNaN(Number(amplitude))) {
    const prev = Number(now) - Number(amplitude)
    if (prev !== 0) {
      const pct = (Number(amplitude) / prev) * 100
      return `${pct >= 0 ? '+' : ''}${pct.toFixed(2)}%`
    }
  }
  if (rate == null || Number.isNaN(Number(rate))) return '--'
  const pct = Number(rate)
  return `${pct >= 0 ? '+' : ''}${pct.toFixed(2)}%`
}
const formatWan = (value?: number | null) => {
  if (value == null || Number.isNaN(Number(value))) return '--'
  return (Number(value) / 10000).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}
const formatCount = (value?: number | null) => {
  if (value == null || Number.isNaN(Number(value))) return '--'
  return Number(value).toLocaleString('zh-CN')
}
const formatTime = (value?: string) => {
  if (!value || !dayjs(value).isValid()) return '--'
  return dayjs(value).format('YYYY-MM-DD HH:mm')
}
const axisDate = (date: string) => (date.length >= 10 ? date.slice(5) : date)
const asList = (params: unknown) => (Array.isArray(params) ? params : [params]) as TipItem[]
const axisText = { color: '#9aa8bd', fontSize: 12 }
const splitLine = { lineStyle: { color: 'rgba(173, 208, 255, 0.08)' } }
const baseGrid = { left: 8, right: 12, top: 36, bottom: 4, containLabel: true }

const renderTrend = (retry = true) => {
  const el = trendRef.value
  if (disposed || !el || !echartsApi) return
  if (el.clientWidth === 0) {
    if (retry) requestAnimationFrame(() => renderTrend(false))
    return
  }
  if (!trendChart) trendChart = echartsApi.init(el)
  const demo = props.trendMode === 'demo'
  const series = []
  if (demo || props.trend.some((item) => item.steam != null)) {
    series.push({
      name: demo ? '演示走势' : 'SteamDT',
      type: 'line',
      showSymbol: false,
      smooth: 0.25,
      data: props.trend.map((item) => item.steam),
      lineStyle: { width: 2, color: '#8ec9f5' },
      itemStyle: { color: '#8ec9f5' },
      areaStyle: {
        color: new echartsApi.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(142, 201, 245, 0.28)' },
          { offset: 1, color: 'rgba(142, 201, 245, 0)' }
        ])
      }
    })
  }
  if (!demo && props.trend.some((item) => item.csqaq != null)) {
    series.push({
      name: 'CSQAQ',
      type: 'line',
      showSymbol: false,
      smooth: 0.2,
      connectNulls: false,
      data: props.trend.map((item) => item.csqaq),
      lineStyle: { width: 2, color: '#d7b56d' },
      itemStyle: { color: '#d7b56d' }
    })
  }
  trendChart.setOption({
    animationDuration: reduceMotion ? 0 : 700,
    backgroundColor: 'transparent',
    textStyle: { fontFamily: '"PingFang SC", "Microsoft YaHei", sans-serif' },
    legend: { top: 0, right: 0, textStyle: { color: '#d5deea', fontSize: 12 } },
    tooltip: {
      trigger: 'axis',
      backgroundColor: '#101826',
      borderColor: 'rgba(173, 208, 255, 0.16)',
      textStyle: { color: '#e8eef7' },
      formatter: (params: unknown) => {
        const list = asList(params)
        const index = list[0]?.dataIndex ?? 0
        const lines = list.map((item) => `${item.seriesName}：${item.data == null ? '--' : Number(item.data).toFixed(2)}`)
        return [props.trend[index]?.date || '', ...lines].join('<br/>')
      }
    },
    grid: baseGrid,
    xAxis: {
      type: 'category',
      data: props.trend.map((item) => axisDate(item.date)),
      axisLabel: axisText,
      axisLine: { lineStyle: { color: 'rgba(173, 208, 255, 0.16)' } },
      axisTick: { show: false }
    },
    yAxis: {
      type: 'value',
      scale: true,
      axisLabel: axisText,
      splitLine,
      axisLine: { show: false },
      axisTick: { show: false }
    },
    series
  }, true)
}
const renderFlow = (retry = true) => {
  const el = flowRef.value
  if (disposed || !el || !echartsApi) return
  if (el.clientWidth === 0) {
    if (retry) requestAnimationFrame(() => renderFlow(false))
    return
  }
  if (!flowChart) flowChart = echartsApi.init(el)
  const demo = props.flowMode === 'demo'
  flowChart.setOption({
    animationDuration: reduceMotion ? 0 : 700,
    backgroundColor: 'transparent',
    legend: { top: 0, right: 0, textStyle: { color: '#d5deea', fontSize: 12 } },
    tooltip: {
      trigger: 'axis',
      backgroundColor: '#101826',
      borderColor: 'rgba(173, 208, 255, 0.16)',
      textStyle: { color: '#e8eef7' },
      formatter: (params: unknown) => {
        const list = asList(params)
        const index = list[0]?.dataIndex ?? 0
        const lines = list.map((item) => {
          const unit = String(item.seriesName).includes('成交量') ? ' 笔' : ' 万元'
          return `${item.seriesName}：${item.data == null ? '--' : Number(item.data).toLocaleString('zh-CN')}${unit}`
        })
        return [props.flow[index]?.date || '', ...lines].join('<br/>')
      }
    },
    grid: baseGrid,
    xAxis: {
      type: 'category',
      data: props.flow.map((item) => axisDate(item.date)),
      axisLabel: axisText,
      axisLine: { lineStyle: { color: 'rgba(173, 208, 255, 0.16)' } },
      axisTick: { show: false }
    },
    yAxis: [
      { type: 'value', axisLabel: axisText, splitLine, axisLine: { show: false }, axisTick: { show: false } },
      { type: 'value', axisLabel: axisText, splitLine: { show: false }, axisLine: { show: false }, axisTick: { show: false } }
    ],
    series: [
      {
        name: demo ? '演示成交额' : '成交额',
        type: 'bar',
        yAxisIndex: 0,
        barMaxWidth: 16,
        data: props.flow.map((item) => (item.turnover == null ? null : Number((item.turnover / 10000).toFixed(2)))),
        itemStyle: { color: 'rgba(142, 201, 245, 0.78)' }
      },
      {
        name: demo ? '演示成交量' : '成交量',
        type: 'line',
        yAxisIndex: 1,
        showSymbol: false,
        data: props.flow.map((item) => item.tradeNum),
        lineStyle: { width: 2, color: '#d5deea' },
        itemStyle: { color: '#d5deea' }
      }
    ]
  }, true)
}
const renderCandle = (retry = true) => {
  const el = candleRef.value
  if (disposed || !el || !echartsApi) return
  if (el.clientWidth === 0) {
    if (retry) requestAnimationFrame(() => renderCandle(false))
    return
  }
  if (!candleChart) candleChart = echartsApi.init(el)
  candleChart.setOption({
    animationDuration: reduceMotion ? 0 : 700,
    backgroundColor: 'transparent',
    tooltip: {
      trigger: 'axis',
      backgroundColor: '#101826',
      borderColor: 'rgba(173, 208, 255, 0.16)',
      textStyle: { color: '#e8eef7' },
      formatter: (params: unknown) => {
        const row = candles[asList(params)[0]?.dataIndex ?? 0]
        if (!row) return ''
        return `${row.date}<br/>开 ${row.open}<br/>收 ${row.close}<br/>高 ${row.high}<br/>低 ${row.low}`
      }
    },
    grid: { ...baseGrid, top: 16 },
    xAxis: {
      type: 'category',
      data: candles.map((item) => axisDate(item.date)),
      axisLabel: axisText,
      axisLine: { lineStyle: { color: 'rgba(173, 208, 255, 0.16)' } },
      axisTick: { show: false }
    },
    yAxis: {
      type: 'value',
      scale: true,
      axisLabel: axisText,
      splitLine,
      axisLine: { show: false },
      axisTick: { show: false }
    },
    series: [{
      type: 'candlestick',
      data: candles.map((item) => [item.open, item.close, item.low, item.high]),
      itemStyle: {
        color: '#e24b4b',
        color0: '#2f9e6b',
        borderColor: '#e24b4b',
        borderColor0: '#2f9e6b'
      }
    }]
  }, true)
}
const renderAll = () => {
  renderTrend()
  renderFlow()
  renderCandle()
}
const startCharts = async () => {
  if (disposed || echartsApi) return
  try {
    echartsApi = await import('echarts')
  } catch {
    chartError.value = true
    return
  }
  if (disposed) return
  renderAll()
  const boxes = [trendRef.value, flowRef.value, candleRef.value].filter((item): item is HTMLElement => Boolean(item))
  resizeObserver = new ResizeObserver(() => {
    trendChart?.resize()
    flowChart?.resize()
    candleChart?.resize()
  })
  boxes.forEach((item) => resizeObserver?.observe(item))
}
watch(() => [props.trend, props.flow, props.trendMode, props.flowMode], () => {
  renderAll()
}, { deep: true })
onMounted(() => {
  reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  const target = sectionRef.value
  if (!target || !('IntersectionObserver' in window)) {
    startCharts()
    return
  }
  sectionObserver = new IntersectionObserver((entries) => {
    if (!entries.some((entry) => entry.isIntersecting)) return
    sectionObserver?.disconnect()
    startCharts()
  }, { rootMargin: '240px' })
  sectionObserver.observe(target)
})
onBeforeUnmount(() => {
  disposed = true
  sectionObserver?.disconnect()
  resizeObserver?.disconnect()
  trendChart?.dispose()
  flowChart?.dispose()
  candleChart?.dispose()
  trendChart = null
  flowChart = null
  candleChart = null
})
</script>

<style scoped>
.quote {
  display: grid;
  grid-template-columns: minmax(240px, 0.9fr) minmax(0, 1.1fr);
  gap: 24px;
  align-items: end;
  margin-bottom: 28px;
  padding: 8px 0 28px;
  border-bottom: 1px solid var(--line);
}
.quote-state {
  color: var(--body);
  font-size: 16px;
}
.quote-name {
  color: var(--muted);
  font-size: 15px;
}
.quote-now {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 12px;
  margin: 6px 0;
}
.quote-now strong {
  font-size: clamp(36px, 4vw, 52px);
  font-weight: 600;
  line-height: 1.1;
  font-variant-numeric: tabular-nums;
}
.quote-now span,
.quote-stats dd {
  font-variant-numeric: tabular-nums;
}
.quote-now span {
  font-size: 18px;
}
.quote-meta,
.chart-head p,
.chart-fallback {
  color: var(--muted);
  font-size: 14px;
  line-height: 1.6;
}
.quote-stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin: 0;
}
.quote-stats dt {
  color: var(--muted);
  font-size: 14px;
}
.quote-stats dd {
  margin: 4px 0 0;
  font-size: 20px;
  font-weight: 600;
}
.quote-now.is-up span { color: var(--up); }
.quote-now.is-down span { color: var(--down); }
.chart-grid {
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 16px;
}
.chart-panel-wide {
  grid-column: 1 / -1;
}
.chart-panel {
  padding: 18px 16px 8px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: #0c1320;
}
.chart-head {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  justify-content: space-between;
  gap: 6px 16px;
  margin-bottom: 8px;
}
.chart-head h3 {
  font-size: 18px;
  font-weight: 600;
}
.chart-box {
  height: 300px;
}
.chart-fallback {
  margin-top: 12px;
}
@media (max-width: 860px) {
  .quote,
  .chart-grid {
    grid-template-columns: 1fr;
  }
  .chart-panel-wide {
    grid-column: auto;
  }
  .quote-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .chart-box {
    height: 240px;
  }
}
</style>
