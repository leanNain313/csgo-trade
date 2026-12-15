import { authIssue, clearSession, epoch, requireLogin, token, user } from './session.js'

let origin = ''
// #ifdef APP-PLUS
origin = import.meta.env.VITE_APP_API_ORIGIN || (import.meta.env.DEV ? 'http://127.0.0.1:8080' : '')
// #endif
// #ifndef APP-PLUS
origin = import.meta.env.VITE_H5_API_ORIGIN || ''
// #endif
const base = origin.replace(/\/$/, '') + '/api'
export function request(path, {method = 'GET', query, data, timeout = 15000, publicApi = false} = {}) {
  const generation = epoch.value
  const search = Object.entries(query || {}).filter(([,value]) => value !== '' && value != null)
    .map(([key,value]) => `${encodeURIComponent(key)}=${encodeURIComponent(value)}`).join('&')
  return new Promise((resolve,reject) => {
    // #ifdef APP-PLUS
    if (!origin) { reject(new Error('尚未配置 App 后端地址')); return }
    if (!import.meta.env.DEV && !/^https:\/\//i.test(origin)) { reject(new Error('发布版 App 接口必须使用 HTTPS')); return }
    // #endif
    uni.request({url:`${base}${path}${search ? `?${search}` : ''}`,method,data,timeout,
      header: token.value && !publicApi ? { Authorization:`Bearer ${token.value}` } : {},
      success({statusCode,data: body}) {
        if (generation !== epoch.value) { reject(new Error('会话已变更')); return }
        const code = Number(body?.code ?? statusCode)
        if ((statusCode === 401 || code === 401) && !publicApi) {
          clearSession(); requireLogin()
        }
        if (statusCode >= 200 && statusCode < 300 && code === 200 && body && typeof body === 'object' && 'data' in body) resolve(body.data)
        else reject(Object.assign(new Error(body?.message || (statusCode === 403 || code === 403 ? '无权限访问' : '请求失败，请重试')), {status:statusCode,code}))
      },
      fail() { reject(new Error(method === 'GET' ? '无法连接后端，请检查连接后重试' : '未收到服务端确认，请先核对最新记录，不要重复提交')) }
    })
  })
}
let checking
export async function ensureSession() {
  if (!token.value) { requireLogin(); return false }
  if (user.value) return true
  const generation = epoch.value
  if (checking?.generation !== generation) {
    const pending = request('/user/me').then(value => {
      if (generation !== epoch.value) return false
      user.value = value
      authIssue.value = ''
      return true
    }).catch(e => {
      if (generation === epoch.value) authIssue.value = e.message
      return false
    }).finally(() => { if (checking?.pending === pending) checking = undefined })
    checking = {generation,pending}
  }
  return checking.pending
}
