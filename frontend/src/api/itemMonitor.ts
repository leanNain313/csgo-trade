import request from '@/utils/request'

/** 当前用户的饰品监控分组，对应后端 ItemMonitorGroupVO。 */
export interface ItemMonitorGroupVO {
  id: number
  userId: number
  groupName: string
  remark?: string
  sortOrder?: number
  /** 1 启用，0 停用 */
  status?: number
  /** 分组内监控饰品数量，仅列表接口返回 */
  itemCount?: number
  createTime?: string
  updateTime?: string
}

/** 分组内的一条监控饰品，名称和图片是加入时从市场目录拷贝的快照。 */
export interface ItemMonitorVO {
  id: number
  userId: number
  groupId: number
  goodId: number
  name: string
  /** 饰品英文名，Steam 市场哈希名 */
  marketHashName?: string
  imageUrl?: string
  wearLevel?: string
  remark?: string
  status?: number
  /** 当前市场价，列表接口从缓存填充 */
  currentPrice?: number
  createTime?: string
  updateTime?: string
}

export interface ItemMonitorGroupSaveDTO {
  groupName: string
  remark?: string
}

export interface ItemMonitorGroupUpdateDTO {
  id: number
  groupName: string
  remark?: string
}

export interface ItemMonitorSaveDTO {
  groupId: number
  goodId: number
  remark?: string
}

export interface ItemMonitorUpdateDTO {
  id: number
  remark?: string
}

export interface ItemMonitorImportDTO {
  groupId: number
  goodIds: number[]
}

/** 库存导入结果：新加入条数，以及分组里已存在被跳过的条数。 */
export interface ItemMonitorImportVO {
  addedCount: number
  skippedCount: number
}

/** 当前登录用户的监控分组。 */
export const listMonitorGroups = () => {
  return request.get<any, ItemMonitorGroupVO[]>('/item-monitor/groups')
}

/** 新建分组，返回带主键的分组，便于立刻切到新标签。 */
export const createMonitorGroup = (data: ItemMonitorGroupSaveDTO) => {
  return request.post<any, ItemMonitorGroupVO>('/item-monitor/groups', data)
}

/** 修改分组名称或备注。 */
export const updateMonitorGroup = (data: ItemMonitorGroupUpdateDTO) => {
  return request.put('/item-monitor/groups', data)
}

/** 删除分组，后端会同时删除分组内的监控饰品。 */
export const deleteMonitorGroup = (id: number) => {
  return request.delete(`/item-monitor/groups/${id}`)
}

/** 某个分组下、且仅属于当前用户的监控饰品。缓存未命中时后端会回源查价，超时放宽。 */
export const listMonitorItems = (groupId: number) => {
  return request.get<any, ItemMonitorVO[]>('/item-monitor/items', { params: { groupId }, timeout: 30000 })
}

/** 按目录 goodId 加入监控，名称和图片由后端从市场目录拷贝。 */
export const createMonitorItem = (data: ItemMonitorSaveDTO) => {
  return request.post<any, ItemMonitorVO>('/item-monitor/items', data)
}

/** 从当前用户持有中的库存导入。同一 goodId 在分组内只保留一条。 */
export const importMonitorItems = (data: ItemMonitorImportDTO) => {
  return request.post<any, ItemMonitorImportVO>('/item-monitor/items/import', data)
}

/** 按拖动后的 id 顺序保存当前分组。页面不展示排序值。 */
export const sortMonitorItems = (data: { groupId: number; ids: number[] }) => {
  return request.put('/item-monitor/items/sort', data)
}

/** 修改监控备注。 */
export const updateMonitorItem = (data: ItemMonitorUpdateDTO) => {
  return request.put('/item-monitor/items', data)
}

/** 从当前分组移除一件饰品。 */
export const deleteMonitorItem = (id: number) => {
  return request.delete(`/item-monitor/items/${id}`)
}
