import { closeTopOverlay } from './overlay.js'
import { currentPage } from './session.js'

export const go = (page, params = {}, options = {}) => {
  const query = Object.entries(params).map(([key, value]) => `${key}=${encodeURIComponent(value)}`).join('&')
  uni.navigateTo({ url: `/pages/${page}/index${query ? `?${query}` : ''}`, ...options })
}
export const tab = (page) => uni.switchTab({ url: `/pages/${page}/index` })
export const back = (fallback = 'index') => {
  if (closeTopOverlay()) return
  return getCurrentPages().length > 1 ? uni.navigateBack() : tab(fallback)
}
export const chooseItem = selected => go('catalog',{}, {events:{selected}})
export function openWith(page, event, value) {
  go(page,{}, {success: ({eventChannel}) => eventChannel.emit(event,value)})
}
export function opener() { const page=currentPage(); return page?.getOpenerEventChannel?.() || page?.$vm?.getOpenerEventChannel?.() }
