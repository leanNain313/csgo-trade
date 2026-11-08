import dayjs from 'dayjs'
import type { KLineData } from 'klinecharts'

/**
 * 周期桶起点，与后端按上海时区对齐的规则一致。
 * 时 K 取整点，4 小时取 0/4/8/12/16/20，日 K 与 7 日取当天 0 点，周 K 取周一 0 点。
 */
export const periodBucketStart = (timestamp: number, period: string) => {
  const value = dayjs(timestamp)
  if (period === '1hour') return value.startOf('hour').valueOf()
  if (period === '4hour') {
    return value.startOf('day').add(Math.floor(value.hour() / 4) * 4, 'hour').valueOf()
  }
  if (period === '1week') {
    const day = value.startOf('day')
    return day.subtract((day.day() + 6) % 7, 'day').valueOf()
  }
  return value.startOf('day').valueOf()
}

/**
 * 最后一根若还在当前周期里，展示时间用现在。已收盘的 K 线保持入库时间。
 */
export const displayBarTime = (timestamp: number, period: string, isLatest: boolean) => {
  if (!isLatest || !Number.isFinite(timestamp)) return timestamp
  const now = Date.now()
  if (periodBucketStart(timestamp, period) !== periodBucketStart(now, period)) return timestamp
  return now
}

/**
 * 图表数据里只改最新一根未收盘 K 线的时间，横轴和十字线才会标出当前时刻。
 */
export const stampLatestBarNow = (bars: KLineData[], period: string): KLineData[] => {
  if (!bars.length) return bars
  const last = bars[bars.length - 1]
  const shown = displayBarTime(last.timestamp, period, true)
  if (shown === last.timestamp) return bars
  const next = bars.slice()
  next[next.length - 1] = { ...last, timestamp: shown }
  return next
}

/**
 * 十字线显示到分钟。横轴上日 K、周 K 只显示日期，未收盘的最后一根显示到分钟。
 */
export const formatKlineAxisDate = (
  timestamp: number,
  type: string,
  period: string,
  latestTimestamp?: number
) => {
  const value = dayjs(timestamp)
  const openBar = latestTimestamp != null && timestamp === latestTimestamp
  const withClock = type !== 'xAxis' || period === '1hour' || period === '4hour' || openBar
  return withClock ? value.format('YYYY-MM-DD HH:mm') : value.format('YYYY-MM-DD')
}

/**
 * 报价条时间。未收盘的最后一根到分钟，已收盘的日 K、周 K 只显示日期。
 */
export const formatKlineQuoteTime = (timestamp: number, period: string, isLatest: boolean) => {
  const shown = displayBarTime(timestamp, period, isLatest)
  const value = dayjs(shown)
  const openNow = isLatest && shown !== timestamp
  if (openNow || period === '1hour' || period === '4hour') return value.format('YYYY-MM-DD HH:mm')
  return value.format('YYYY-MM-DD')
}
