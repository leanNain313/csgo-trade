import request from '@/utils/request'
import type { PageResult } from '@/types'

export interface ItemCategoryVO {
  id: number
  parentId?: number | null
  level: number
  categoryName: string
  legacyItemTypeId?: number
  sortOrder?: number
  parentName?: string
  itemCount?: number
  children?: ItemCategoryVO[]
}

export interface CategoryMarketItem {
  id: number
  goodId: number
  name: string
  marketHashName?: string
  wearLevel?: string
  status?: number
  /** 1 已关联当前分类 */
  linked?: number
}

export const getCategoryTree = () => {
  return request.get<any, ItemCategoryVO[]>('/item-category/tree')
}

export const getLevel2Categories = (parentId?: number) => {
  return request.get<any, ItemCategoryVO[]>('/item-category/level2', { params: { parentId } })
}

export const saveCategory = (data: Partial<ItemCategoryVO>) => {
  return request.post('/item-category', data)
}

export const updateCategory = (data: Partial<ItemCategoryVO>) => {
  return request.put('/item-category', data)
}

export const deleteCategory = (id: number) => {
  return request.delete(`/item-category/${id}`)
}

/** 差量合并。id 是发起方并保留，absorbedId 的饰品补进来后删除该分类。 */
export const mergeCategory = (id: number, absorbedId: number) => {
  return request.post(`/item-category/${id}/merge`, { absorbedId })
}

/** 分类管理分页。keyword 按分类名称模糊匹配。 */
export const getCategoryPage = (params: { current: number; size: number; keyword?: string }) => {
  return request.get<any, PageResult<ItemCategoryVO>>('/item-category/page', { params })
}

/** 关联饰品弹窗。linkedOnly 为 true 时只返回已勾选饰品。 */
export const getCategoryItems = (categoryId: number, params: {
  current: number
  size: number
  keyword?: string
  linkedOnly?: boolean
}) => {
  return request.get<any, PageResult<CategoryMarketItem>>(`/item-category/${categoryId}/items`, { params })
}

/** 勾选立即关联，取消勾选只解除当前分类。 */
export const setCategoryItemLinked = (categoryId: number, marketItemId: number, linked: boolean) => {
  return request.put(`/item-category/${categoryId}/items/${marketItemId}`, null, { params: { linked } })
}
