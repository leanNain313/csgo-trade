const TOKEN_KEY = 'token'
const USER_KEY = 'user'

export type UserRole = 'USER' | 'ADMIN'
export type MemberLevel = 'FREE' | 'PLUS' | 'PRO'

export interface AuthUser {
  id: number
  username: string
  email: string
  role: UserRole
  /** 会员等级，未登录时为空 */
  memberLevel?: MemberLevel
  /** 会员到期时间 */
  memberExpireTime?: string | null
  /** 角色编码集合 */
  roles?: string[]
  /** RBAC 权限码集合 */
  permissions?: string[]
  token?: string
}

export const getToken = () => {
  return localStorage.getItem(TOKEN_KEY)
}

export const setToken = (token: string) => {
  localStorage.setItem(TOKEN_KEY, token)
}

export const removeToken = () => {
  localStorage.removeItem(TOKEN_KEY)
}

export const getUser = (): AuthUser | null => {
  const user = localStorage.getItem(USER_KEY)
  return user ? JSON.parse(user) : null
}

export const setUser = (user: AuthUser) => {
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

export const removeUser = () => {
  localStorage.removeItem(USER_KEY)
}

export const logout = () => {
  removeToken()
  removeUser()
}

export const isAdmin = () => getUser()?.role === 'ADMIN'

/**
 * 判断本地缓存的登录用户是否具备某个 RBAC 权限码。
 * 管理员直接放行，与后端的权限切面保持一致。
 */
export const hasPermission = (permission?: string) => {
  if (!permission) return true
  const user = getUser()
  if (!user) return false
  if (user.role === 'ADMIN') return true
  // 老版本缓存的用户信息没有 permissions 字段，此时交给后端校验，避免误拦截
  if (!user.permissions) return true
  return user.permissions.includes(permission)
}

export const hasAnyPermission = (permissions?: string[]) => {
  if (!permissions || !permissions.length) return true
  return permissions.some((permission) => hasPermission(permission))
}

export const getRoleLabel = (role?: string) => {
  return role === 'ADMIN' ? '管理员' : '普通用户'
}

export const getMemberLevel = (): MemberLevel => {
  return getUser()?.memberLevel || 'FREE'
}

export const getMemberLabel = (level?: string) => {
  if (level === 'PRO') return '专业版'
  if (level === 'PLUS') return '进阶版'
  return '免费版'
}

export const getMemberColor = (level?: string) => {
  if (level === 'PRO') return 'gold'
  if (level === 'PLUS') return 'blue'
  return 'default'
}

export const getUserInitial = (username?: string) => {
  if (!username) return 'U'
  return username.slice(0, 1).toUpperCase()
}
