import request from '@/utils/request'
import type { CacheStatusVO, JobConfigVO, CatalogCacheMetaVO } from '@/types'

export const getCacheStatus = () => {
  return request.get<any, CacheStatusVO[]>('/admin/cache/status')
}

export const refreshCache = (cacheType: string) => {
  return request.post<any, { message?: string; meta?: CatalogCacheMetaVO }>(`/admin/cache/refresh/${cacheType}`)
}

export const clearCache = (cacheType: string) => {
  return request.delete<any, { message: string }>(`/admin/cache/clear/${cacheType}`)
}

export interface JobHandlerVO {
  code: string
  name: string
  description?: string
  defaultCron: string
}

export interface JobSaveDTO {
  jobName: string
  description?: string
  handler: string
  cron: string
  enabled?: boolean
}

export const listJobs = () => {
  return request.get<any, JobConfigVO[]>('/admin/jobs')
}

export const listJobHandlers = () => {
  return request.get<any, JobHandlerVO[]>('/admin/jobs/handlers')
}

export const createJob = (data: JobSaveDTO) => {
  return request.post<any, JobConfigVO>('/admin/jobs', data)
}

export const updateJob = (jobId: string, data: { cron?: string; enabled?: boolean }) => {
  return request.put<any, JobConfigVO>(`/admin/jobs/${jobId}`, data)
}

export const deleteJob = (jobId: string) => {
  return request.delete<any, string>(`/admin/jobs/${jobId}`)
}

export const runJob = (jobId: string) => {
  return request.post<any, { status: string; message: string }>(`/admin/jobs/${jobId}/run`)
}

export const bindCsqaqIp = () => {
  return request.post<any, { queued?: boolean; message?: string; lastResult?: Record<string, unknown> }>(
    '/admin/csqaq/bind-ip'
  )
}
