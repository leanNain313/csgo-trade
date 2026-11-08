import request from '@/utils/request'
import type {
  BroadMarketDataStatusVO,
  BroadMarketKlineWindowVO,
  BroadMarketOverviewVO,
  BroadMarketRefreshVO,
  BroadMarketTurnoverVO
} from '@/types'

export const getBroadIndex = (options?: { silent?: boolean }) => {
  return request.get<any, BroadMarketOverviewVO>('/broad-market/index', {
    silent: options?.silent
  })
}

/** 按滑动窗口读取大盘 K 线。beforeMs 为空取最新一段，否则取更早历史。silent 用于宣传页，避免未登录时被踢去登录。 */
export const getBroadKline = (
  period: string,
  source = 'CSQAQ',
  indexId?: number,
  limit?: number,
  beforeMs?: number,
  options?: { silent?: boolean }
) => {
  return request.get<any, BroadMarketKlineWindowVO>('/broad-market/kline', {
    params: { period, source, indexId, limit, beforeMs },
    silent: options?.silent
  })
}

/** 管理员按闭区间补同步 SteamDT K 线。日期格式 YYYY-MM-DD。 */
export const syncBroadKlineRange = (period: string, startDate: string, endDate: string) => {
  return request.post<any, BroadMarketRefreshVO>('/broad-market/kline/sync', {
    period,
    startDate,
    endDate
  }, {
    timeout: 120000
  })
}

export const getBroadMarketMeta = () => {
  return request.get<any, BroadMarketDataStatusVO[]>('/broad-market/meta')
}

/** 按日期区间读取每日成交额。silent 用于宣传页，未登录失败时不跳转登录。 */
export const getBroadMarketTurnover = (startDate?: string, endDate?: string, options?: { silent?: boolean }) => {
  return request.get<any, BroadMarketTurnoverVO[]>('/broad-market/turnover', {
    params: { startDate, endDate },
    silent: options?.silent
  })
}

export const refreshBroadMarket = () => {
  return request.post<any, BroadMarketRefreshVO>('/broad-market/refresh', null, {
    timeout: 30000
  })
}
