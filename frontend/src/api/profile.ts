import request from '@/utils/request'

export interface PrincipalAdjustDTO {
  changeType: 'ADD' | 'SUB'
  amount: number
  remark?: string
}

export interface PrincipalLogVO {
  id: number
  changeType: 'ADD' | 'SUB'
  amount: number
  principalAfter: number
  remark?: string
  createTime: string
}

export interface PriceChangeVO {
  goodId: number
  itemName: string
  price: number
  prevPrice: number
  changeAmount: number
  changeRate?: number | null
  snapshotTime: string
  prevSnapshotTime?: string
  actualMinutes?: number
  compareText: string
}

export interface ProfileOverviewVO {
  principal: number
  remainingPrincipal: number
  totalAmount: number
  loss: number
  profit: number
  realizedLoss: number
  realizedProfit: number
  floatingLoss: number
  floatingProfit: number
  inventoryCost: number
  inventoryMarketValue: number
  inventoryCount: number
  pricedCount: number
  intervalMinutes: number
  compareLabel: string
  snapshotTime?: string | null
  priceChanges: PriceChangeVO[]
  principalLogs: PrincipalLogVO[]
}

/** 个人中心总览：本金、剩余本金、目前总金额和最近一轮饰品涨跌。 */
export const getProfileOverview = () => {
  return request.get<any, ProfileOverviewVO>('/profile/overview', { timeout: 70000 })
}

/** 增加或减少本金，返回调整后的总览。 */
export const adjustPrincipal = (data: PrincipalAdjustDTO) => {
  return request.post<any, ProfileOverviewVO>('/profile/principal', data, { timeout: 70000 })
}
