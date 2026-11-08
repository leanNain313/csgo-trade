<template>
  <div class="task-entry">
    <a-badge :count="runningCount" :offset="[-2, 4]">
      <a-button type="text" title="任务中心" @click="openDrawer">
        <template #icon><ClockCircleOutlined class="task-icon" /></template>
      </a-button>
    </a-badge>
    <a-drawer v-model:open="open" title="最近任务" placement="right" :width="isMobile ? '100%' : 420">
      <a-space style="margin-bottom: 8px">
        <a-button size="small" type="link" :loading="loading" @click="load(false)">刷新</a-button>
        <a-button size="small" type="link" @click="goCenter">打开任务中心</a-button>
      </a-space>
      <a-list :data-source="records" :loading="loading" :locale="{ emptyText: '暂无任务' }">
        <template #renderItem="{ item }">
          <a-list-item class="task-item" @click="openDetail(item.id)">
            <a-list-item-meta :title="item.taskName" :description="describe(item)" />
            <a-tag :color="statusColor(item.status)">{{ statusText(item.status) }}</a-tag>
          </a-list-item>
        </template>
      </a-list>
    </a-drawer>
    <a-modal v-model:open="detailVisible" title="任务详情" :footer="null" :width="isMobile ? '100%' : 640">
      <a-spin :spinning="detailLoading">
        <a-descriptions v-if="current" :column="1" bordered size="small">
          <a-descriptions-item label="任务名">{{ current.taskName }}</a-descriptions-item>
          <a-descriptions-item label="类型">{{ typeText(current.taskType) }}</a-descriptions-item>
          <a-descriptions-item label="状态">
            <a-tag :color="statusColor(current.status)">{{ statusText(current.status) }}</a-tag>
          </a-descriptions-item>
          <a-descriptions-item label="耗时">{{ current.costMs == null ? '-' : `${current.costMs} ms` }}</a-descriptions-item>
          <a-descriptions-item label="开始时间">{{ formatTime(current.startTime) }}</a-descriptions-item>
          <a-descriptions-item label="结束时间">{{ formatTime(current.endTime) }}</a-descriptions-item>
          <a-descriptions-item label="描述">{{ current.description || '-' }}</a-descriptions-item>
          <a-descriptions-item v-if="current.errorMsg" label="失败原因">{{ current.errorMsg }}</a-descriptions-item>
        </a-descriptions>
      </a-spin>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ClockCircleOutlined } from '@ant-design/icons-vue'
import dayjs from 'dayjs'
import { getTask, recentTasks, type JobTask } from '@/api/task'
import { isAdmin } from '@/utils/auth'
import { useWindowSize } from '@/hooks/useWindowSize'

const router = useRouter()
const { isMobile } = useWindowSize()
const open = ref(false)
const loading = ref(false)
const records = ref<JobTask[]>([])
const runningCount = ref(0)
const detailVisible = ref(false)
const detailLoading = ref(false)
const current = ref<JobTask | null>(null)
let timer: number | undefined

const statusText = (status: string) => ({
  PENDING: '待执行',
  RUNNING: '执行中',
  SUCCESS: '已完成',
  FAIL: '失败'
} as Record<string, string>)[status] || status

const statusColor = (status: string) => ({
  PENDING: 'orange',
  RUNNING: 'blue',
  SUCCESS: 'green',
  FAIL: 'red'
} as Record<string, string>)[status] || 'default'

const typeText = (taskType: string) => ({
  MANUAL: '手动',
  SCHEDULED: '定时',
  QUEUE: '队列'
} as Record<string, string>)[taskType] || taskType

const formatTime = (value?: string) => (value ? dayjs(value).format('MM-DD HH:mm:ss') : '-')

const describe = (task: JobTask) => `${typeText(task.taskType)} · ${formatTime(task.createTime)}`

/** 拉取最近 20 条。后台轮询静默失败，避免打断当前页面。 */
const load = async (silent = false) => {
  if (!isAdmin()) return
  if (!silent) loading.value = true
  try {
    const res = await recentTasks(20, silent)
    records.value = res.records || []
    runningCount.value = res.runningCount || 0
  } catch {
    // 轮询失败时保留当前列表
  } finally {
    if (!silent) loading.value = false
  }
}

const openDrawer = () => {
  open.value = true
  load(false)
}

const openDetail = async (id: number) => {
  detailVisible.value = true
  detailLoading.value = true
  try {
    current.value = await getTask(id)
  } finally {
    detailLoading.value = false
  }
}

const goCenter = () => {
  open.value = false
  router.push('/admin/tasks')
}

onMounted(() => {
  load(true)
  timer = window.setInterval(() => load(true), 5000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.task-entry {
  display: flex;
  align-items: center;
}

.task-icon {
  font-size: 20px;
}

.task-item {
  cursor: pointer;
}
</style>
