import request from '@/utils/request'

/** 第三方接口最近一次探活结果，字段与后端 ThirdPartyApiStatusVO 一致 */
export interface ThirdPartyApiStatus {
  code: string
  /** 平台类型，用于头部筛选 */
  type: string
  typeName?: string
  name: string
  targetUrl: string
  status: 'UP' | 'DOWN' | 'UNKNOWN' | string
  /** false 时定时探活和手动测试都不再请求该接口 */
  enabled?: boolean
  latencyMs?: number
  message?: string
  checkedAt?: string
}

/** 监控页列表。silent 用于轮询，避免失败时重复弹出错误。 */
export const listThirdPartyApis = (silent = false) => {
  return request.get<any, ThirdPartyApiStatus[]>('/admin/third-party-apis', { silent })
}

/** 手动测试。接口立即返回，实际执行在任务中心。已关闭的接口会被拒绝。 */
export const testThirdPartyApi = (code: string) => {
  return request.post<any, { queued?: boolean; message?: string }>(`/admin/third-party-apis/${code}/test`)
}

/** 开启或关闭单个接口的探活。 */
export const setThirdPartyApiEnabled = (code: string, enabled: boolean) => {
  return request.put<any, unknown>(`/admin/third-party-apis/${code}/enabled`, { enabled })
}
