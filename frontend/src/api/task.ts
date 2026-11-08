import request from '@/utils/request'

/** 任务中心记录，字段与后端 SysJobTaskVO 一致 */
export interface JobTask {
  id: number
  taskType: 'MANUAL' | 'SCHEDULED' | 'QUEUE' | 'PROBE'
  taskName: string
  taskKey?: string
  status: 'PENDING' | 'RUNNING' | 'SUCCESS' | 'FAIL'
  content?: string
  description?: string
  costMs?: number
  errorMsg?: string
  triggerType?: string
  requestId?: string
  creator?: string
  startTime?: string
  endTime?: string
  createTime?: string
  updateTime?: string
}

export interface TaskPage {
  records: JobTask[]
  total: number
  current: number
  size: number
  runningCount: number
}

export interface TaskQuery {
  status?: string
  taskType?: string
  keyword?: string
  current?: number
  size?: number
}

/** 分页查询任务。silent 用于页面轮询，避免失败时反复弹出提示。 */
export const listTasks = (params: TaskQuery, silent = false) => {
  return request.get<any, TaskPage>('/admin/tasks', { params, silent })
}

/** 最近任务，供右上角抽屉使用。 */
export const recentTasks = (limit = 20, silent = false) => {
  return request.get<any, { records: JobTask[]; runningCount: number }>('/admin/tasks/recent', {
    params: { limit },
    silent
  })
}

/** 任务详情。 */
export const getTask = (id: number) => {
  return request.get<any, JobTask>(`/admin/tasks/${id}`)
}

/** 失败任务重试。队列任务重新入队，手动与定时任务再执行一次。 */
export const retryTask = (id: number) => {
  return request.post<any, void>(`/admin/tasks/${id}/retry`)
}

/** 删除任务。执行中的任务会被后端拒绝。 */
export const deleteTask = (id: number) => {
  return request.delete<any, void>(`/admin/tasks/${id}`)
}
