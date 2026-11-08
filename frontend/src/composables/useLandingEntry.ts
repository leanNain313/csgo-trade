import { useRouter } from 'vue-router'
import { getToken } from '@/utils/auth'

/** 宣传页进入产品的真实入口：已登录去统计，未登录去登录页并带回跳。 */
export function useLandingEntry() {
  const router = useRouter()
  const goExperience = () => {
    if (getToken()) {
      router.push('/statistics')
      return
    }
    router.push({ path: '/login', query: { redirect: '/statistics' } })
  }
  const goLogin = () => {
    router.push('/login')
  }
  const goRegister = () => {
    router.push({ path: '/login', query: { tab: 'register' } })
  }
  return { goExperience, goLogin, goRegister }
}
