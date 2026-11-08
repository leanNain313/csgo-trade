export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}

export interface ItemType {
  id: number
  typeName: string
}

export interface ItemCategoryVO {
  id: number
  parentId?: number
  level: number
  categoryName: string
  legacyItemTypeId?: number
  sortOrder?: number
  parentName?: string
  itemCount?: number
  children?: ItemCategoryVO[]
}

export interface User {
  id: number
  username: string
  email: string
  role: 'USER' | 'ADMIN'
  token: string
}

export interface ItemVO {
  id: number
  itemName: string
  itemTypeId?: number
  typeName?: string
  categoryL1Id?: number
  categoryL2Id?: number
  categoryL2Name?: string
  categoryIds?: number[]
  categoryNames?: string
  goodId?: number
  marketHashName?: string
  imageUrl?: string
  counterType: string
  wearLevel: string
  isSold: number
  purchasePrice: number
  purchaseTime: string
  currentPrice?: number
  unrealizedPnl?: number
  priceUpdatedAt?: string
}

export interface InventoryGroupVO {
  goodId?: number
  itemName: string
  marketHashName?: string
  imageUrl?: string
  categoryL1Id?: number
  categoryL2Id?: number
  categoryL2Name?: string
  categoryIds?: number[]
  categoryNames?: string
  count: number
  totalPurchasePrice: number
  avgPurchasePrice?: number
  currentPrice?: number
  totalUnrealizedPnl?: number
  priceUpdatedAt?: string
  wearLevel?: string
  items: ItemVO[]
}

export interface MarketItemVO {
  id: number
  goodId: number
  name: string
  marketHashName: string
  imageUrl?: string
  categoryL1Id?: number
  categoryL2Id?: number
  categoryL1Name?: string
  categoryL2Name?: string
  categoryNames?: string
  wearLevel?: string
  isStattrak?: number
  /** 1 启用，0 停用 */
  status?: number
}

export interface ItemPurchaseDTO {
  goodId: number
  categoryL2Id?: number
  itemName?: string
  itemTypeId?: number
  counterType: string
  wearLevel: string
  price: number
  transactionTime: string
}

export interface ItemSellDTO {
  itemId: number
  price: number
  transactionTime: string
  platformFeeRate: number
}

export interface TransactionVO {
  id: number
  itemId: number
  itemName: string
  typeName: string
  counterType: string
  wearLevel: string
  transactionType: string
  price: number
  transactionTime: string
  platformFeeRate?: number
  profit?: number
  profitRate?: number
}

export interface ChartDataVO {
  date: string
  value: number
}

export interface UnrealizedCalendarVO {
  date: string
  value: number
  maxPnl: number
  minPnl: number
  settled?: boolean
}

export interface PieDataVO {
  name: string
  value: number
}

export interface StatisticsVO {
  totalPurchase: number
  totalSell: number
  totalProfit: number
  totalProfitRate: number
  inventoryValue: number
  purchaseChart: ChartDataVO[]
  sellChart: ChartDataVO[]
  profitChart: ChartDataVO[]
  profitByType: PieDataVO[]
}

export interface CacheStatusVO {
  cacheType: string
  cacheKey: string
  loaded: boolean
  itemCount?: number
  ttlSeconds?: number
  lastRefreshAt?: string
  description?: string
}

export interface JobConfigVO {
  jobId: string
  jobName: string
  description?: string
  handler?: string
  handlerName?: string
  cron: string
  enabled: boolean
  lastRunAt?: string
  lastRunStatus?: string
  lastRunMessage?: string
}

export interface CatalogCacheMetaVO {
  categoryRefreshedAt?: string
  marketRefreshedAt?: string
  categoryCount?: number
  marketCount?: number
}

export interface BroadMarketRefreshVO {
  lastRefreshedAt?: string
  message?: string
  indexOk?: boolean
  klineOk?: boolean
  summaryOk?: boolean
  klineSuccessCount?: number
  klineTotalCount?: number
}

export interface CsqaqIndexQuoteVO {
  name?: string
  now?: number
  amplitude?: number
  rate?: number
  todayHigh?: number
  todayLow?: number
  consecutiveDays?: number
  updatedAt?: string
}

export interface BroadMarketOverviewVO {
  broadMarketIndex?: number
  diffYesterday?: number
  diffYesterdayRatio?: number
  todayTurnover?: number
  todayTradeNum?: number
  todayAddNum?: number
  todayAddValuation?: number
  todayTradeAmountRatio?: number
  todayTradeVolumeRatio?: number
  todayAddNumRatio?: number
  todayAddAmountRatio?: number
  yesterdayTurnover?: number
  yesterdayTradeNum?: number
  yesterdayAddNum?: number
  yesterdayAddValuation?: number
  csqaqIndex?: CsqaqIndexQuoteVO
  observedAt?: string
  upstreamUpdateTime?: number
  riseFallType?: string
  riseFallDays?: number
  performanceScore?: number
}

export interface BroadMarketKlinePointVO {
  time: number
  open: number
  close: number
  high: number
  low: number
  volume?: number
  /** 成交额，SteamDT 返回，CSQAQ 可能为空 */
  turnover?: number
}

/** 大盘 K 线滑动窗口响应 */
export interface BroadMarketKlineWindowVO {
  points: BroadMarketKlinePointVO[]
  /** 当前最早一根之前是否还有历史可加载 */
  hasMore: boolean
}

export interface BroadMarketTurnoverVO {
  date: string
  turnover: number
  firstTurnover?: number
  turnoverDelta?: number
  tradeNum?: number
  addNum?: number
  addValuation?: number
  firstObservedAt?: string
  lastObservedAt?: string
  snapshotCount?: number
}

export interface BroadMarketDataStatusVO {
  source: string
  dataset: string
  period?: string
  lastSuccessAt?: string
  lastAttemptAt?: string
  lastError?: string
  stale: boolean
}
