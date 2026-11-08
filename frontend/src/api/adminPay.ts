import request from '@/utils/request'
import type { PageResult } from '@/api/openPlatform'
import type { PayOrderVO } from '@/api/member'

/** 退款流水 */
export interface RefundRecordVO {
  id: number
  refundNo: string
  orderNo: string
  providerTradeNo?: string | null
  amount: number
  reason?: string | null
  status: 'REQUESTED' | 'PROCESSING' | 'SUCCESS' | 'FAILED'
  operatorId?: number | null
  requestedAt?: string
  completedAt?: string | null
  resultPayload?: string | null
  updateTime?: string
}

/** 待退款任务 */
export interface RefundTaskVO {
  id: number
  taskNo: string
  orderNo: string
  refundAmount: number
  reason?: string | null
  operatorId: number
  status: 'PENDING' | 'PROCESSING' | 'DONE' | 'FAILED'
  attemptCount: number
  nextRetryAt?: string | null
  lastError?: string | null
  createTime?: string
  updateTime?: string
}

/** 支付异常单 */
export interface PayExceptionVO {
  id: number
  exceptionNo: string
  orderNo?: string | null
  payRecordId?: number | null
  refundRecordId?: number | null
  exceptionType: string
  expectedAmount?: number | null
  actualAmount?: number | null
  details?: string | null
  status: 'OPEN' | 'PROCESSING' | 'RESOLVED' | 'IGNORED'
  resolution?: string | null
  resolvedBy?: number | null
  resolvedAt?: string | null
  createTime?: string
}

/** 支付渠道配置 */
export interface PayChannelConfigVO {
  channelCode: string
  environment: string
  appId: string
  gatewayUrl: string
  notifyUrl: string
  returnUrl: string
  signType: string
  charset: string
  enabled: number
  /** 应用私钥是否已配置（库中密文或环境变量） */
  privateKeyConfigured: boolean
  /** 支付宝公钥是否已配置（库中密文或环境变量） */
  publicKeyConfigured: boolean
  /** 密钥来源：DATABASE / ENVIRONMENT / MIXED / NONE */
  keySource: string
  /** 是否已配置密钥加密主密码 PAY_SECRET_KEY */
  secretKeyConfigured: boolean
  /** 主密钥来源：ENVIRONMENT / FILE / NONE */
  secretKeySource?: string
  /** 是否已满足拉起支付的全部条件 */
  ready?: boolean
  /** 未满足的条件列表 */
  readyBlockers?: string[]
  /** 不影响下单但需关注的提醒项 */
  readyWarnings?: string[]
  updatedBy?: number | null
  updateTime?: string
  /** 提交用：应用私钥明文，留空表示不修改 */
  appPrivateKey?: string
  /** 提交用：支付宝公钥明文，留空表示不修改 */
  alipayPublicKey?: string
  /** 提交用：清空库中密钥并回退环境变量 */
  clearKeys?: boolean
}

/** 后台：支付订单分页 */
export const pagePayOrders = (params: {
  current: number
  size: number
  status?: string
  keyword?: string
}) => {
  return request.get<any, PageResult<PayOrderVO>>('/admin/pay/orders/page', { params })
}

/** 后台：订单退款流水 */
export const fetchOrderRefunds = (orderNo: string) => {
  return request.get<any, RefundRecordVO[]>(`/admin/pay/orders/${orderNo}/refunds`)
}

/** 后台：申请退款 */
export const applyRefund = (data: { orderNo: string; amount?: number; reason?: string }) => {
  return request.post<any, RefundTaskVO>('/admin/pay/refunds/apply', data)
}

/** 后台：立即执行退款任务 */
export const executeRefundTask = (id: number) => {
  return request.post<any, string>(`/admin/pay/refunds/tasks/${id}/execute`)
}

/** 后台：待退款任务分页 */
export const pageRefundTasks = (params: {
  current: number
  size: number
  status?: string
  orderNo?: string
}) => {
  return request.get<any, PageResult<RefundTaskVO>>('/admin/pay/refunds/tasks/page', { params })
}

/** 后台：支付异常分页 */
export const pagePayExceptions = (params: {
  current: number
  size: number
  status?: string
  orderNo?: string
}) => {
  return request.get<any, PageResult<PayExceptionVO>>('/admin/pay/exceptions/page', { params })
}

/** 后台：处理支付异常 */
export const resolvePayException = (id: number, status: string, resolution?: string) => {
  return request.put<any, void>(`/admin/pay/exceptions/${id}/resolve`, undefined, {
    params: { status, resolution }
  })
}

/** 后台：支付渠道配置 */
export const fetchPayChannel = () => {
  return request.get<any, PayChannelConfigVO>('/admin/pay/channel')
}

/** 后台：保存支付渠道配置 */
export const savePayChannel = (data: Partial<PayChannelConfigVO>) => {
  return request.put<any, PayChannelConfigVO>('/admin/pay/channel', data)
}
