import request from '@/utils/request'

export interface PlatformWatchItemVO {
  goodId: number
  name: string
  marketHashName?: string
  imageUrl?: string
  wearLevel?: string
  categoryL1Id?: number
  categoryL2Id?: number
  categoryL1Name?: string
  categoryL2Name?: string
  categoryNames?: string
  followerCount?: number
  /** 1 表示平台自己的关注里有这件饰品 */
  platformWatching?: number
}

export interface PlatformWatchUserVO {
  userId: number
  username?: string
}

/** 平台关注饰品，按 good_id 去重。 */
export const listPlatformWatch = (params: {
  userId?: number
  keyword?: string
  categoryIds?: string
}) => {
  return request.get<any, PlatformWatchItemVO[]>('/admin/item-watch', { params })
}

export const listPlatformWatchUsers = () => {
  return request.get<any, PlatformWatchUserVO[]>('/admin/item-watch/users')
}

/** 平台把目录饰品加入自己的关注。已有 K 线时后端只做差量同步。 */
export const addPlatformWatch = (goodId: number) => {
  return request.post('/admin/item-watch/items', { goodId })
}

/** 取消平台关注。不删除用户关注，也不删除已入库 K 线。 */
export const removePlatformWatch = (goodId: number) => {
  return request.delete(`/admin/item-watch/items/${goodId}`)
}

/** 对勾选饰品做差量同步。goodIds 不能为空。 */
export const syncPlatformKlineDelta = (goodIds: number[]) => {
  return request.post<any, { queued: number }>('/admin/item-watch/sync-delta', { goodIds }, { timeout: 60000 })
}

/** 对勾选饰品做全量同步。goodIds 不能为空。 */
export const syncPlatformKlineFull = (goodIds: number[]) => {
  return request.post<any, { queued: number }>('/admin/item-watch/sync-full', { goodIds }, { timeout: 60000 })
}

/** 手动导入一根饰品的小时、日或周 K 线。payload 为包含 data 数组的 JSON 文本。 */
export const importPlatformKline = (data: {
  goodId: number
  period: '1hour' | '1day' | '1week'
  payload: string
}) => {
  return request.post<any, { saved: number }>('/admin/item-watch/sync-manual', data, { timeout: 120000 })
}
