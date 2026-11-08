import request from '@/utils/request'
import type { BroadMarketKlineWindowVO } from '@/types'

export interface ItemKlineTrendVO {
  goodId: number
  closes: number[]
}

/** 监控列表走势，缓存 5 分钟，不阻塞主列表。 */
export const getItemKlineTrends = (goodIds: number[]) => {
  return request.get<any, ItemKlineTrendVO[]>('/item-kline/trends', {
    params: { goodIds: goodIds.join(',') }
  })
}

/** 饰品 K 线一页的根数。向左翻页时沿用同一页大小。 */
export const ITEM_KLINE_PAGE_SIZE = 300

/** 读取已落库的饰品 K 线。before 表示只取早于该时间的下一页。 */
export const getItemKline = (goodId: number, period = '1day', before?: number) => {
  return request.get<any, BroadMarketKlineWindowVO>('/item-kline', {
    params: { goodId, period, limit: ITEM_KLINE_PAGE_SIZE, before }
  })
}
