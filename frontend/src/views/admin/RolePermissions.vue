<template>
  <div class="rbac-page">
    <div class="page-head">
      <div>
        <h2>角色权限</h2>
        <p>角色决定后台可访问的功能；会员等级只决定额度，不影响这里的权限。</p>
      </div>
      <a-button type="primary" @click="openCreateRole">新建角色</a-button>
    </div>

    <div class="rbac-body">
      <div class="role-panel">
        <a-spin :spinning="roleLoading">
          <div
            v-for="role in roles"
            :key="role.id"
            class="role-item"
            :class="{ active: role.id === activeRoleId }"
            @click="selectRole(role)"
          >
            <div class="role-line">
              <span class="role-name">{{ role.roleName }}</span>
              <a-tag :color="role.builtin === 1 ? 'gold' : 'blue'" class="role-tag">
                {{ role.builtin === 1 ? '内置' : '自定义' }}
              </a-tag>
            </div>
            <div class="role-sub">
              <code>{{ role.roleCode }}</code>
              <span>{{ role.permissionCount }} 项权限 · {{ role.userCount }} 人</span>
            </div>
          </div>
          <a-empty v-if="!roleLoading && !roles.length" description="暂无角色" />
        </a-spin>
      </div>

      <div class="perm-panel">
        <a-spin :spinning="permLoading">
          <template v-if="activeRole">
            <div class="perm-head">
              <div>
                <h3>{{ activeRole.roleName }}</h3>
                <p class="perm-sub">{{ activeRole.description || '暂无说明' }}</p>
              </div>
              <a-space>
                <a-button size="small" @click="openEditRole(activeRole)">编辑角色</a-button>
                <a-button type="primary" size="small" :loading="saving" @click="handleSave">保存权限</a-button>
              </a-space>
            </div>
            <a-alert
              v-if="activeRole.roleCode === 'ADMIN'"
              type="info"
              show-icon
              message="管理员角色默认拥有全部权限，且接口校验对管理员放行；此处调整主要用于界面展示。"
              style="margin-bottom: 14px"
            />
            <div v-for="group in permissionModules" :key="group.module" class="module-block">
              <div class="module-head">
                <a-checkbox
                  :checked="isModuleChecked(group)"
                  :indeterminate="isModuleIndeterminate(group)"
                  @change="(event) => toggleModule(group, event.target.checked)"
                >
                  {{ group.module }}
                </a-checkbox>
                <span class="module-count">{{ selectedCount(group) }} / {{ group.permissions.length }}</span>
              </div>
              <a-checkbox-group v-model:value="selectedPermIds" class="module-items">
                <a-row :gutter="[12, 8]">
                  <a-col v-for="perm in group.permissions" :key="perm.id" :xs="24" :sm="12" :md="8">
                    <a-checkbox :value="perm.id">
                      {{ perm.permName }}
                      <code class="perm-code">{{ perm.permCode }}</code>
                    </a-checkbox>
                  </a-col>
                </a-row>
              </a-checkbox-group>
            </div>
          </template>
          <a-empty v-else description="请选择左侧角色" />
        </a-spin>
      </div>
    </div>

    <a-modal v-model:open="roleModalVisible" :title="editingRole ? '编辑角色' : '新建角色'" :confirm-loading="savingRole" @ok="handleRoleSubmit">
      <a-form layout="vertical">
        <a-form-item label="角色编码" required>
          <a-input
            v-model:value="roleForm.roleCode"
            :disabled="!!editingRole"
            placeholder="大写字母开头，如 OPERATOR"
            maxlength="32"
          />
        </a-form-item>
        <a-form-item label="角色名称" required>
          <a-input v-model:value="roleForm.roleName" maxlength="64" />
        </a-form-item>
        <a-form-item label="说明">
          <a-input v-model:value="roleForm.description" maxlength="200" />
        </a-form-item>
        <a-row :gutter="12">
          <a-col :span="12">
            <a-form-item label="状态">
              <a-switch
                :checked="roleForm.status === 1"
                checked-children="启用"
                un-checked-children="停用"
                @change="(checked) => (roleForm.status = checked ? 1 : 0)"
              />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="排序">
              <a-input-number v-model:value="roleForm.sortOrder" :min="0" style="width: 100%" />
            </a-form-item>
          </a-col>
        </a-row>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { message } from 'ant-design-vue'
import {
  createRbacRole,
  fetchPermissionModules,
  fetchRbacRoles,
  fetchRolePermissionIds,
  saveRolePermissions,
  updateRbacRole,
  type RbacPermissionModuleVO,
  type RbacRoleVO
} from '@/api/rbac'

const roleLoading = ref(false)
const permLoading = ref(false)
const saving = ref(false)
const savingRole = ref(false)
const roles = ref<RbacRoleVO[]>([])
const permissionModules = ref<RbacPermissionModuleVO[]>([])
const selectedPermIds = ref<number[]>([])
const activeRoleId = ref<number | null>(null)
const activeRole = computed(() => roles.value.find((role) => role.id === activeRoleId.value) || null)

const roleModalVisible = ref(false)
const editingRole = ref<RbacRoleVO | null>(null)
const roleForm = reactive({ roleCode: '', roleName: '', description: '', status: 1, sortOrder: 10 })

const loadRoles = async () => {
  roleLoading.value = true
  try {
    roles.value = await fetchRbacRoles()
    if (!activeRoleId.value && roles.value.length) {
      await selectRole(roles.value[0])
    }
  } finally {
    roleLoading.value = false
  }
}

const loadPermissions = async () => {
  permLoading.value = true
  try {
    permissionModules.value = await fetchPermissionModules()
  } finally {
    permLoading.value = false
  }
}

const selectRole = async (role: RbacRoleVO) => {
  activeRoleId.value = role.id
  permLoading.value = true
  try {
    const ids = await fetchRolePermissionIds(role.id)
    selectedPermIds.value = ids || []
  } finally {
    permLoading.value = false
  }
}

const selectedCount = (group: RbacPermissionModuleVO) =>
  group.permissions.filter((perm) => selectedPermIds.value.includes(perm.id)).length

const isModuleChecked = (group: RbacPermissionModuleVO) =>
  group.permissions.length > 0 && selectedCount(group) === group.permissions.length

const isModuleIndeterminate = (group: RbacPermissionModuleVO) => {
  const count = selectedCount(group)
  return count > 0 && count < group.permissions.length
}

const toggleModule = (group: RbacPermissionModuleVO, checked: boolean) => {
  const ids = group.permissions.map((perm) => perm.id)
  if (checked) {
    selectedPermIds.value = Array.from(new Set([...selectedPermIds.value, ...ids]))
  } else {
    selectedPermIds.value = selectedPermIds.value.filter((id) => !ids.includes(id))
  }
}

const handleSave = async () => {
  if (!activeRole.value) return
  saving.value = true
  try {
    await saveRolePermissions(activeRole.value.id, selectedPermIds.value)
    message.success('权限已保存，相关用户下次请求即生效')
    await loadRoles()
  } finally {
    saving.value = false
  }
}

const openCreateRole = () => {
  editingRole.value = null
  roleForm.roleCode = ''
  roleForm.roleName = ''
  roleForm.description = ''
  roleForm.status = 1
  roleForm.sortOrder = 10
  roleModalVisible.value = true
}

const openEditRole = (role: RbacRoleVO) => {
  editingRole.value = role
  roleForm.roleCode = role.roleCode
  roleForm.roleName = role.roleName
  roleForm.description = role.description || ''
  roleForm.status = role.status
  roleForm.sortOrder = role.sortOrder
  roleModalVisible.value = true
}

const handleRoleSubmit = async () => {
  if (!roleForm.roleName.trim()) {
    message.warning('请填写角色名称')
    return
  }
  savingRole.value = true
  try {
    if (editingRole.value) {
      await updateRbacRole(editingRole.value.id, {
        roleName: roleForm.roleName.trim(),
        description: roleForm.description.trim() || undefined,
        status: roleForm.status,
        sortOrder: roleForm.sortOrder
      })
    } else {
      if (!roleForm.roleCode.trim()) {
        message.warning('请填写角色编码')
        return
      }
      await createRbacRole({
        roleCode: roleForm.roleCode.trim().toUpperCase(),
        roleName: roleForm.roleName.trim(),
        description: roleForm.description.trim() || undefined,
        status: roleForm.status,
        sortOrder: roleForm.sortOrder
      })
    }
    roleModalVisible.value = false
    message.success('已保存')
    await loadRoles()
  } finally {
    savingRole.value = false
  }
}

onMounted(async () => {
  await loadPermissions()
  await loadRoles()
})
</script>

<style scoped>
.rbac-page {
  padding: 4px;
}

.page-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.page-head h2 {
  margin: 0;
  font-size: 20px;
}

.page-head p {
  margin: 6px 0 0;
  color: #64748b;
  font-size: 13px;
}

.rbac-body {
  display: grid;
  grid-template-columns: 260px minmax(0, 1fr);
  gap: 16px;
}

.role-panel {
  border: 1px solid #e6ebf2;
  border-radius: 14px;
  padding: 8px;
  background: #fff;
  max-height: 70vh;
  overflow-y: auto;
}

.role-item {
  padding: 10px 12px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.18s, box-shadow 0.18s;
}

.role-item + .role-item {
  margin-top: 4px;
}

.role-item:hover {
  background: #f5f8fd;
}

.role-item.active {
  background: rgba(22, 119, 255, 0.08);
  box-shadow: inset 0 0 0 1px rgba(22, 119, 255, 0.35);
}

.role-line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.role-name {
  font-weight: 600;
  color: #0f172a;
}

.role-tag {
  margin: 0;
}

.role-sub {
  margin-top: 4px;
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #94a3b8;
}

.role-sub code {
  color: #64748b;
}

.perm-panel {
  border: 1px solid #e6ebf2;
  border-radius: 14px;
  padding: 18px 20px;
  background: #fff;
  max-height: 70vh;
  overflow-y: auto;
}

.perm-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 14px;
}

.perm-head h3 {
  margin: 0;
  font-size: 16px;
}

.perm-sub {
  margin: 4px 0 0;
  font-size: 12px;
  color: #94a3b8;
}

.module-block {
  padding: 12px 14px;
  border: 1px solid #eef2f7;
  border-radius: 12px;
}

.module-block + .module-block {
  margin-top: 10px;
}

.module-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.module-count {
  font-size: 12px;
  color: #94a3b8;
}

.perm-code {
  margin-left: 4px;
  font-size: 11px;
  color: #94a3b8;
}

@media (max-width: 900px) {
  .rbac-body {
    grid-template-columns: 1fr;
  }

  .role-panel,
  .perm-panel {
    max-height: none;
  }
}
</style>
