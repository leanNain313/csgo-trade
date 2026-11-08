import request from '@/utils/request'
import type { PageResult } from '@/types'

export interface MarketItemVO {
  id: number
  goodId: number
  name: string
  marketHashName: string
  categoryL1Id?: number
  categoryL2Id?: number
  categoryL1Name?: string
  categoryL2Name?: string
  categoryNames?: string
  wearLevel?: string
  isStattrak?: number
  status?: number
  updateTime?: string
}

/** categoryIds 为逗号分隔的分类 ID，后端会连同下级一起匹配。 */
export const suggestMarketItems = (
  keyword: string,
  categoryIds?: number[],
  limit = 20,
  signal?: AbortSignal
) => {
  return request.get<any, MarketItemVO[]>('/market-item/suggest', {
    params: {
      keyword,
      categoryIds: categoryIds?.length ? categoryIds.join(',') : undefined,
      limit
    },
    timeout: 30000,
    signal
  })
}

export const getMarketItemPage = (params: {
  current?: number
  size?: number
  keyword?: string
  categoryIds?: string
  status?: number
}) => {
  return request.get<any, PageResult<MarketItemVO>>('/market-item/page', { params })
}

export const updateMarketItemCategory = (id: number, categoryL1Id: number, categoryL2Id: number) => {
  return request.put(`/market-item/${id}/category`, null, { params: { categoryL1Id, categoryL2Id } })
}

export const updateMarketItemStatus = (id: number, status: number) => {
  return request.put(`/market-item/${id}/status`, null, { params: { status } })
}

export const importMarketCatalog = (filePath?: string) => {
  return request.post('/market-item/import', null, { params: { filePath } })
}

export const syncMarketCatalog = () => {
  return request.post('/market-item/sync')
}
