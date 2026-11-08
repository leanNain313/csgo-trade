import request from '@/utils/request'

export interface RbacRoleVO {
  id: number
  roleCode: string
  roleName: string
  description?: string
  builtin: number
  status: number
  sortOrder: number
  permissionCount: number
  userCount: number
}

export interface RbacPermissionVO {
  id: number
  permCode: string
  permName: string
  module: string
  sortOrder: number
}

export interface RbacPermissionModuleVO {
  module: string
  permissions: RbacPermissionVO[]
}

export interface RbacUserRoleVO {
  userId: number
  username: string
  roleIds: number[]
  roles: RbacRoleVO[]
}

export const fetchRbacRoles = () => request.get<any, RbacRoleVO[]>('/admin/rbac/roles')
export const createRbacRole = (data: { roleCode: string; roleName: string; description?: string; status?: number; sortOrder?: number }) =>
  request.post<any, RbacRoleVO>('/admin/rbac/roles', data)
export const updateRbacRole = (id: number, data: { roleName: string; description?: string; status?: number; sortOrder?: number }) =>
  request.put<any, RbacRoleVO>(`/admin/rbac/roles/${id}`, data)
export const fetchPermissionModules = () =>
  request.get<any, RbacPermissionModuleVO[]>('/admin/rbac/permissions')
export const fetchRolePermissionIds = (roleId: number) =>
  request.get<any, number[]>(`/admin/rbac/roles/${roleId}/permissions`)
export const saveRolePermissions = (roleId: number, permIds: number[]) =>
  request.put<any, void>(`/admin/rbac/roles/${roleId}/permissions`, { roleId, permIds })
export const fetchUserRoles = (userId: number) =>
  request.get<any, RbacUserRoleVO>(`/admin/rbac/users/${userId}/roles`)
export const saveUserRoles = (userId: number, roleIds: number[]) =>
  request.put<any, void>(`/admin/rbac/users/${userId}/roles`, { userId, roleIds })
