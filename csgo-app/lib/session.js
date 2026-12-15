import { shallowRef } from 'vue'
import { last } from './domain.mjs'

export const currentPage = () => last(getCurrentPages())

const key = 'skin-ledger-session-v2'
let saved = ''
try { saved = uni.getStorageSync(key) || '' } catch {}
export const token = shallowRef(saved)
export const user = shallowRef(null)
export const authIssue = shallowRef('')
export const epoch = shallowRef(0)
let next
let redirecting = false
export const tabs = ['index','inventory','trades','watch','profile']
export const routes = [...tabs,'statistics','item','trade-form','trade-detail','watch-detail','catalog','holdings','sell','kline']
export function startSession(value) {
  if (!value?.token) throw new Error('服务端未返回登录凭证')
  uni.setStorageSync(key, value.token)
  epoch.value++
  token.value = value.token
  user.value = value
  authIssue.value = ''
}
export function clearSession() {
  epoch.value++
  token.value = ''
  user.value = null
  authIssue.value = ''
  try { uni.removeStorageSync(key) } catch {}
}
export function requireLogin({ resume = true } = {}) {
  const page = currentPage()
  const name = /^pages\/([^/]+)\/index$/.exec(page?.route || '')?.[1]
  if (name === 'auth' || redirecting) return
  next = resume && routes.includes(name) ? { name, params: page.options || {} } : undefined
  redirecting = true
  uni.reLaunch({url:'/pages/auth/index', complete: () => { redirecting = false }})
}
export function signedIn() {
  const target = next
  next = undefined
  const name = target?.name || 'index'
  const query = Object.entries(target?.params || {}).filter(([key]) => /^[\w-]+$/.test(key))
    .map(([key,value]) => `${key}=${encodeURIComponent(String(value))}`).join('&')
  // Restore the target, never a stored submission or editor draft.
  const safe = (['catalog','holdings','sell'].includes(name) || (name==='trade-detail' && !target?.params?.date)) ? 'trades' : name
  uni.reLaunch({url:`/pages/${safe}/index${!tabs.includes(safe) && safe === name && query ? `?${query}` : ''}`})
}
