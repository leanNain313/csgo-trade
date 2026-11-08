import request from '@/utils/request'
import type { PageResult } from '@/api/openPlatform'

/** 会员等级编码 */
export type MemberLevel = 'FREE' | 'PLUS' | 'PRO'

/** 会员权益档位。-1 表示不限制。 */
export interface MemberPlanVO {
  id?: number
  level: MemberLevel
  levelName: string
  description?: string
  priceMonth: number
  monitorGroupLimit: number
  monitorItemLimit: number
  openApiEnabled: number
  openApiTokenLimit: number
  openApiRateLimitPerMinute: number
  aiMonthlyLimit: number
  sortOrder?: number
  status?: number
  updateTime?: string
}

/** 各项额度用量 */
export interface MemberUsageVO {
  monitorGroupUsed: number
  monitorGroupLimit: number
  monitorItemUsed: number
  monitorItemLimit: number
  openApiEnabled: number
  openApiTokenUsed: number
  openApiTokenLimit: number
  aiUsed: number
  aiMonthlyLimit: number
}

/** 当前会员快照 */
export interface MemberSnapshotVO {
  userId: number
  username: string
  role: string
  memberLevel: MemberLevel
  memberLevelName: string
  memberExpireTime?: string | null
  expired?: boolean
  plan: MemberPlanVO
  usage: MemberUsageVO
  roles: string[]
  permissions: string[]
}

/** 兑换码 */
export interface MemberRedeemCodeVO {
  id: number
  code: string
  level: MemberLevel
  durationDays: number
  status: 'UNUSED' | 'USED' | 'DISABLED'
  expireTime?: string | null
  usedByUserId?: number | null
  usedByUsername?: string | null
  usedTime?: string | null
  batchNo?: string
  remark?: string
  createTime: string
}

/** 核销结果 */
export interface MemberRedeemResultVO {
  level: MemberLevel
  levelName: string
  addedDays: number
  expireTime?: string | null
  message: string
}

export interface MemberRedeemGenerateDTO {
  level: MemberLevel
  durationDays: number
  quantity: number
  expireTime?: string | null
  remark?: string
}

/** 上架的会员档位，会员中心展示 */
export const fetchMemberPlans = () => {
  return request.get<any, MemberPlanVO[]>('/member/plans')
}

/** 当前会员快照 */
export const fetchMemberSnapshot = () => {
  return request.get<any, MemberSnapshotVO>('/member/me')
}

/** 核销兑换码 */
export const redeemMemberCode = (code: string) => {
  return request.post<any, MemberRedeemResultVO>('/member/redeem', { code })
}

/** AI 次数（预留） */
export const fetchAiUsage = () => {
  return request.get<any, { used: number; limit: number; enforced: boolean; hint: string }>('/member/me/ai-usage')
}

/** 支付下单结果 */
export interface PayOrderCreateVO {
  orderNo: string
  amount: number
  status: string
  expireTime?: string
  payFormHtml: string
  reused: boolean
}

/** 商户订单 */
export interface PayOrderVO {
  id: number
  orderNo: string
  userId: number
  username?: string
  planLevel: MemberLevel
  durationMonths: number
  subject: string
  amount: number
  refundableAmount?: number
  status: string
  statusText: string
  expireTime?: string
  paidTime?: string
  createTime?: string
}

/** 下单，返回支付宝收银台表单 HTML */
export const createPayOrder = (level: MemberLevel, months = 1) => {
  return request.post<any, PayOrderCreateVO>('/pay/orders', { level, months })
}

/** 支付是否可用 */
export const fetchPayReady = () => {
  return request.get<any, { enabled: boolean }>('/pay/ready')
}

/** 查询我的订单 */
export const fetchPayOrder = (orderNo: string) => {
  return request.get<any, PayOrderVO>(`/pay/orders/${orderNo}`)
}

/** 主动向支付宝查单并同步 */
export const syncPayOrder = (orderNo: string) => {
  return request.post<any, PayOrderVO>(`/pay/orders/${orderNo}/sync`)
}

/** 我的最近订单 */
export const fetchMyPayOrders = (limit = 10) => {
  return request.get<any, PayOrderVO[]>('/pay/orders', { params: { limit } })
}

/** 后台：全部档位 */
export const fetchAdminMemberPlans = () => {
  return request.get<any, MemberPlanVO[]>('/admin/member/plans')
}

/** 后台：修改档位额度 */
export const updateAdminMemberPlan = (data: Partial<MemberPlanVO> & { level: MemberLevel }) => {
  return request.put<any, MemberPlanVO>('/admin/member/plans', data)
}

/** 后台：批量生成兑换码 */
export const generateRedeemCodes = (data: MemberRedeemGenerateDTO) => {
  return request.post<any, MemberRedeemCodeVO[]>('/admin/member/codes/generate', data)
}

/** 后台：分页查询兑换码 */
export const pageRedeemCodes = (params: {
  current: number
  size: number
  level?: string
  status?: string
  keyword?: string
}) => {
  return request.get<any, PageResult<MemberRedeemCodeVO>>('/admin/member/codes/page', { params })
}

/** 后台：停用兑换码 */
export const disableRedeemCode = (id: number) => {
  return request.put<any, void>(`/admin/member/codes/${id}/disable`)
}

/** 后台：为用户开通或续期会员 */
export const grantUserMembership = (
  userId: number,
  data: { level: MemberLevel; durationDays?: number; expireTime?: string | null; remark?: string }
) => {
  return request.put<any, MemberSnapshotVO>(`/admin/member/users/${userId}/membership`, data)
}
