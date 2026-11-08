import { onMounted, ref } from 'vue'
import dayjs from 'dayjs'
import { getBroadIndex, getBroadKline, getBroadMarketTurnover } from '@/api/marketBroad'
import type { BroadMarketKlinePointVO, BroadMarketOverviewVO } from '@/types'
import { getToken } from '@/utils/auth'

export type LandingSeriesMode = 'live' | 'demo'

export interface LandingTrendPoint {
  date: string
  steam: number | null
  csqaq: number | null
}

export interface LandingFlowPoint {
  date: string
  /** 成交额，单位元 */
  turnover: number | null
  tradeNum: number | null
}

const normalizeTime = (time?: number) => {
  const value = Number(time)
  if (!Number.isFinite(value)) return null
  return value < 1e12 ? value * 1000 : value
}

/** 合成指数，只用于未登录或接口失败时的演示图。 */
const buildDemoTrend = (): LandingTrendPoint[] => {
  const start = dayjs().subtract(47, 'day')
  return Array.from({ length: 48 }, (_, index) => {
    const wave = Math.sin(index / 6) * 16 + Math.cos(index / 13) * 7
    return {
      date: start.add(index, 'day').format('YYYY-MM-DD'),
      steam: Math.round((1094 + wave + index * 0.28) * 100) / 100,
      csqaq: null
    }
  })
}

/** 合成成交额与成交量，单位分别为元和笔。 */
const buildDemoFlow = (): LandingFlowPoint[] => {
  const start = dayjs().subtract(29, 'day')
  return Array.from({ length: 30 }, (_, index) => ({
    date: start.add(index, 'day').format('YYYY-MM-DD'),
    turnover: Math.round(82000000 + Math.sin(index / 5) * 12000000 + index * 180000),
    tradeNum: Math.round(140000 + Math.cos(index / 4) * 18000)
  }))
}

const toLinePoints = (points: BroadMarketKlinePointVO[]) => {
  return points.flatMap((point) => {
    const ms = normalizeTime(point.time)
    const value = Number(point.close)
    if (ms == null || !Number.isFinite(value)) return []
    return [{ date: dayjs(ms).format('YYYY-MM-DD'), value }]
  }).sort((a, b) => a.date.localeCompare(b.date))
}

const mergeTrend = (
  steam: { date: string; value: number }[],
  csqaq: { date: string; value: number }[]
): LandingTrendPoint[] => {
  const dates = Array.from(new Set([...steam.map((item) => item.date), ...csqaq.map((item) => item.date)])).sort()
  const steamMap = new Map(steam.map((item) => [item.date, item.value]))
  const csqaqMap = new Map(csqaq.map((item) => [item.date, item.value]))
  return dates.map((date) => ({
    date,
    steam: steamMap.get(date) ?? null,
    csqaq: csqaqMap.get(date) ?? null
  }))
}

/**
 * 宣传页行情。指数快照走公开接口；K 线与成交额需要登录，失败时保留演示序列。
 * 演示序列是固定公式生成的，不能当作市场结果。
 */
export function useLandingMarket() {
  const loading = ref(true)
  const failed = ref(false)
  const overview = ref<BroadMarketOverviewVO | null>(null)
  const trend = ref<LandingTrendPoint[]>(buildDemoTrend())
  const trendMode = ref<LandingSeriesMode>('demo')
  const flow = ref<LandingFlowPoint[]>(buildDemoFlow())
  const flowMode = ref<LandingSeriesMode>('demo')
  const loadKline = async (source: 'STEAMDT' | 'CSQAQ') => {
    try {
      const data = await getBroadKline('1day', source, undefined, 90, undefined, { silent: true })
      return toLinePoints(data?.points || [])
    } catch {
      return []
    }
  }
  const loadFlow = async () => {
    const end = dayjs().format('YYYY-MM-DD')
    const start = dayjs().subtract(89, 'day').format('YYYY-MM-DD')
    try {
      const rows = await getBroadMarketTurnover(start, end, { silent: true })
      return (rows || []).flatMap((row) => {
        if (!row?.date) return []
        const turnover = row.turnover == null ? null : Number(row.turnover)
        const tradeNum = row.tradeNum == null ? null : Number(row.tradeNum)
        return [{
          date: dayjs(row.date).isValid() ? dayjs(row.date).format('YYYY-MM-DD') : String(row.date),
          turnover: turnover != null && Number.isFinite(turnover) ? turnover : null,
          tradeNum: tradeNum != null && Number.isFinite(tradeNum) ? tradeNum : null
        }]
      }).sort((a, b) => a.date.localeCompare(b.date))
    } catch {
      return []
    }
  }
  const load = async () => {
    loading.value = true
    failed.value = false
    try {
      overview.value = await getBroadIndex({ silent: true })
    } catch {
      overview.value = null
      failed.value = true
    } finally {
      loading.value = false
    }
    if (getToken()) {
      const [steam, csqaq, flowRows] = await Promise.all([
        loadKline('STEAMDT'),
        loadKline('CSQAQ'),
        loadFlow()
      ])
      const merged = mergeTrend(steam, csqaq)
      if (merged.length >= 2) {
        trend.value = merged
        trendMode.value = 'live'
      }
      if (flowRows.length >= 2 && flowRows.some((row) => row.turnover != null)) {
        flow.value = flowRows
        flowMode.value = 'live'
      }
    }
  }
  onMounted(() => {
    load()
  })
  return { loading, failed, overview, trend, trendMode, flow, flowMode }
}
