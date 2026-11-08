<template>
  <div class="user-panel" @click="emit('logout')">
    <div class="user-avatar">{{ initial }}</div>
    <div v-if="!collapsed" class="user-info">
      <div class="user-name">{{ user?.username || '未登录' }}</div>
      <div class="user-role">
        <span class="member-tag" :class="memberClass">{{ memberLabel }}</span>
        <span>{{ roleLabel }}</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { AuthUser } from '@/utils/auth'
import { getMemberLabel, getRoleLabel, getUserInitial } from '@/utils/auth'

const props = defineProps<{
  user: AuthUser | null
  collapsed?: boolean
}>()

const emit = defineEmits<{
  logout: []
}>()

const initial = computed(() => getUserInitial(props.user?.username))
const roleLabel = computed(() => getRoleLabel(props.user?.role))
const memberLabel = computed(() => getMemberLabel(props.user?.memberLevel))
const memberClass = computed(() => {
  const level = props.user?.memberLevel
  if (level === 'PRO') return 'is-pro'
  if (level === 'PLUS') return 'is-plus'
  return 'is-free'
})
</script>

<style scoped>
.user-panel {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
  cursor: pointer;
  flex-shrink: 0;
  transition: background 0.2s;
}

.user-panel:hover {
  background: rgba(255, 255, 255, 0.06);
}

.user-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: linear-gradient(135deg, #1677ff, #69b1ff);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 600;
  flex-shrink: 0;
}

.user-info {
  min-width: 0;
}

.user-name {
  color: #fff;
  font-size: 14px;
  font-weight: 500;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.user-role {
  color: rgba(255, 255, 255, 0.55);
  font-size: 12px;
  margin-top: 2px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.member-tag {
  padding: 0 6px;
  border-radius: 6px;
  font-size: 11px;
  line-height: 17px;
  border: 1px solid transparent;
}

.member-tag.is-free {
  color: rgba(255, 255, 255, 0.65);
  border-color: rgba(255, 255, 255, 0.24);
}

.member-tag.is-plus {
  color: #8ec9f5;
  border-color: rgba(142, 201, 245, 0.5);
  background: rgba(142, 201, 245, 0.12);
}

.member-tag.is-pro {
  color: #ffd666;
  border-color: rgba(255, 214, 102, 0.55);
  background: rgba(255, 214, 102, 0.14);
}
</style>
