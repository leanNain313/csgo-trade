import { onBackPress } from '@dcloudio/uni-app'
import { currentPage } from './session.js'

const active = []
export function registerOverlay(close) {
  const entry = { close, page: currentPage() }
  active.push(entry)
  return () => {
    const index = active.indexOf(entry)
    if (index >= 0) active.splice(index, 1)
  }
}

export function closeTopOverlay() {
  const page = currentPage()
  for (let i = active.length - 1; i >= 0; i--) {
    if (active[i].page === page) {
      active[i].close()
      return true
    }
  }
  return false
}

export function useOverlayBack() {
  onBackPress(({ from }) => from !== 'navigateBack' && closeTopOverlay())
}
