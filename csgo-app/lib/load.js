import { ref, shallowRef, onUnmounted } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { ensureSession } from './request.js'
import { epoch } from './session.js'
export function useLoad(fetch, {auto = true} = {}) {
  const data = shallowRef(null), loading = ref(false), error = ref('')
  let seq = 0
  async function load() {
    const id = ++seq, generation = epoch.value
    loading.value = true; error.value = ''
    try {
      if (!await ensureSession()) return
      const value = await fetch()
      if (id === seq && generation === epoch.value) data.value = value
    } catch (e) { if (id === seq && generation === epoch.value) error.value = e.message }
    finally { if (id === seq) loading.value = false }
  }
  if (auto) onShow(load)
  onUnmounted(() => { seq++ })
  return {data,loading,error,load}
}
