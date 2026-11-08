import request from '@/utils/request'

/** 开放平台令牌。列表接口不返回明文。 */
export interface OpenApiTokenVO {
  id: number
  name: string
  tokenPrefix: string
  status: 'ENABLED' | 'DISABLED'
  /** 1 全 IP 开放，0 仅白名单 */
  allowAllIp: number
  remark?: string
  createTime: string
  updateTime: string
}

/** 创建或重置后多一次明文，关闭后无法再查。 */
export interface OpenApiTokenCreatedVO extends OpenApiTokenVO {
  plainToken: string
}

export interface OpenApiIpWhitelistVO {
  id: number
  tokenId: number
  tokenName?: string
  ip: string
  remark?: string
  createTime: string
}

/** 调用日志不含接口返回结果。 */
export interface OpenApiCallLogVO {
  id: number
  tokenId?: number
  tokenName?: string
  ip: string
  apiName: string
  route: string
  params?: string
  httpStatus: number
  status: 'SUCCESS' | 'FAIL'
  errorMsg?: string
  costMs: number
  createTime: string
}

export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
  pages: number
}

export const pageOpenApiTokens = (params: { current: number; size: number; keyword?: string }) => {
  return request.get<any, PageResult<OpenApiTokenVO>>('/open-platform/tokens/page', { params })
}

export const createOpenApiToken = (data: { name: string; remark?: string; allowAllIp?: number }) => {
  return request.post<any, OpenApiTokenCreatedVO>('/open-platform/tokens', data)
}

export const updateOpenApiTokenStatus = (id: number, status: 'ENABLED' | 'DISABLED') => {
  return request.put<any, void>(`/open-platform/tokens/${id}/status`, { status })
}

/** 1 为任意 IP 可调用，0 为只允许白名单。 */
export const updateOpenApiTokenAllowAllIp = (id: number, allowAllIp: number) => {
  return request.put<any, void>(`/open-platform/tokens/${id}/allow-all-ip`, { allowAllIp })
}

export const resetOpenApiToken = (id: number) => {
  return request.post<any, OpenApiTokenCreatedVO>(`/open-platform/tokens/${id}/reset`)
}

export const pageOpenApiIpWhitelist = (params: { current: number; size: number; tokenId?: number }) => {
  return request.get<any, PageResult<OpenApiIpWhitelistVO>>('/open-platform/ip-whitelist/page', { params })
}

export const createOpenApiIpWhitelist = (data: { tokenId: number; ip: string; remark?: string }) => {
  return request.post<any, void>('/open-platform/ip-whitelist', data)
}

export const deleteOpenApiIpWhitelist = (id: number) => {
  return request.delete<any, void>(`/open-platform/ip-whitelist/${id}`)
}

export const pageOpenApiCallLogs = (params: {
  current: number
  size: number
  tokenId?: number
  apiName?: string
  status?: string
  startDate?: string
  endDate?: string
}) => {
  return request.get<any, PageResult<OpenApiCallLogVO>>('/open-platform/call-logs/page', { params })
}

/** 开放接口。path 是唯一标识。 */
export interface OpenApiParamDoc {
  name: string
  /** 参数位置，目前为 query */
  in?: string
  type?: string
  required?: boolean
  description?: string
}

export interface OpenApiEndpointVO {
  id: number
  path: string
  httpMethod: string
  name: string
  summary: string
  description?: string
  /** 请求参数文档 JSON 数组原文 */
  paramDoc?: string
  responseDoc?: string
  status: 'OPEN' | 'CLOSED'
  /** 每个令牌每分钟可调用次数 */
  rateLimitPerMinute: number
  sortOrder: number
  createTime?: string
  updateTime?: string
}

export interface OpenApiEndpointDocDTO {
  path: string
  name: string
  summary: string
  description?: string
  paramDoc?: string
  responseDoc?: string
}

export const listOpenApiEndpoints = () => {
  return request.get<any, OpenApiEndpointVO[]>('/open-platform/apis')
}

export const updateOpenApiEndpointStatus = (data: { path: string; status: 'OPEN' | 'CLOSED' }) => {
  return request.put<any, void>('/open-platform/apis/status', data)
}

export const updateOpenApiEndpointRateLimit = (data: { path: string; rateLimitPerMinute: number }) => {
  return request.put<any, void>('/open-platform/apis/rate-limit', data)
}

export const updateOpenApiEndpointDoc = (data: OpenApiEndpointDocDTO) => {
  return request.put<any, void>('/open-platform/apis/doc', data)
}

// ------------------------------------------------------------------
// 会员自助令牌（/api/open-api），限流由会员等级决定，用户不可设置
// ------------------------------------------------------------------

export const pageMyOpenApiTokens = (params: { current: number; size: number; keyword?: string }) => {
  return request.get<any, PageResult<OpenApiTokenVO>>('/open-api/tokens/page', { params })
}

export const createMyOpenApiToken = (data: { name: string; remark?: string; allowAllIp?: number }) => {
  return request.post<any, OpenApiTokenCreatedVO>('/open-api/tokens', data)
}

export const updateMyOpenApiTokenStatus = (id: number, status: 'ENABLED' | 'DISABLED') => {
  return request.put<any, void>(`/open-api/tokens/${id}/status`, { status })
}

export const updateMyOpenApiTokenAllowAllIp = (id: number, allowAllIp: number) => {
  return request.put<any, void>(`/open-api/tokens/${id}/allow-all-ip`, { allowAllIp })
}

export const resetMyOpenApiToken = (id: number) => {
  return request.post<any, OpenApiTokenCreatedVO>(`/open-api/tokens/${id}/reset`)
}

export const pageMyIpWhitelist = (params: { current: number; size: number; tokenId?: number }) => {
  return request.get<any, PageResult<OpenApiIpWhitelistVO>>('/open-api/ip-whitelist/page', { params })
}

export const createMyIpWhitelist = (data: { tokenId: number; ip: string; remark?: string }) => {
  return request.post<any, void>('/open-api/ip-whitelist', data)
}

export const deleteMyIpWhitelist = (id: number) => {
  return request.delete<any, void>(`/open-api/ip-whitelist/${id}`)
}
