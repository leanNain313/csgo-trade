import request from '@/utils/request'
import type { InventoryGroupVO } from '@/types'

/** 批量拉取库存饰品市价写入共用缓存，并返回已拼好 currentPrice 的分组列表。 */
export const refreshPrices = () => {
  return request.post<any, {
    refreshedCount: number
    priceUpdatedAt: string | null
    groups: InventoryGroupVO[]
  }>('/price/refresh', null, {
    timeout: 70000
  })
}

/** 分组库存。市价与饰品监控共用 10 分钟缓存，未命中时服务端会回源，首次打开可能较慢。 */
export const getGroupedInventory = (params?: { itemName?: string; categoryIds?: string; uncategorized?: boolean }) => {
  return request.get<any, InventoryGroupVO[]>('/price/inventory/grouped', { params, timeout: 70000 })
}
