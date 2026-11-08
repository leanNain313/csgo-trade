<template>
  <div>
    <a-form :layout="isMobile ? 'vertical' : 'inline'" style="margin-bottom: 16px">
      <a-form-item label="状态">
        <a-select
          v-model:value="filters.status"
          allow-clear
          placeholder="全部"
          :style="{ width: isMobile ? '100%' : '140px' }"
          @change="handleSearch"
        >
          <a-select-option value="PENDING">待执行</a-select-option>
          <a-select-option value="RUNNING">执行中</a-select-option>
          <a-select-option value="SUCCESS">已完成</a-select-option>
          <a-select-option value="FAIL">失败</a-select-option>
        </a-select>
      </a-form-item>
      <a-form-item label="类型">
        <a-select
          v-model:value="filters.taskType"
          allow-clear
          placeholder="全部"
          :style="{ width: isMobile ? '100%' : '140px' }"
          @change="handleSearch"
        >
          <a-select-option value="MANUAL">手动</a-select-option>
          <a-select-option value="SCHEDULED">定时</a-select-option>
          <a-select-option value="QUEUE">队列</a-select-option>
          <a-select-option value="PROBE">探活</a-select-option>
        </a-select>
      </a-form-item>
      <a-form-item label="关键字">
        <a-input-search
          v-model:value="filters.keyword"
          placeholder="名称 / 描述 / 标识"
          :style="{ width: isMobile ? '100%' : '220px' }"
          @search="handleSearch"
        />
      </a-form-item>
      <a-form-item>
        <a-button type="primary" :loading="loading" :block="isMobile" @click="load(false)">刷新</a-button>
      </a-form-item>
    </a-form>
    <a-table
      :columns="isMobile ? mobileColumns : columns"
      :data-source="records"
      :loading="loading"
      row-key="id"
      size="middle"
      :pagination="pagination"
      :scroll="isMobile ? { x: 720 } : undefined"
      @change="handleTableChange"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'taskType'">
          {{ typeText(record.taskType) }}
        </template>
        <template v-if="column.key === 'status'">
          <a-tag :color="statusColor(record.status)">{{ statusText(record.status) }}</a-tag>
        </template>
        <template v-if="column.key === 'costMs'">
          {{ record.costMs == null ? '-' : `${record.costMs} ms` }}
        </template>
        <template v-if="column.key === 'startTime'">
          {{ formatTime(record.startTime) }}
        </template>
        <template v-if="column.key === 'endTime'">
          {{ formatTime(record.endTime) }}
        </template>
        <template v-if="column.key === 'action'">
          <a-space>
            <a-button type="link" size="small" @click="openDetail(record.id)">详情</a-button>
            <a-button
              v-if="record.status === 'FAIL'"
              type="link"
              size="small"
              :loading="retryingId === record.id"
              @click="handleRetry(record.id)"
            >
              重试
            </a-button>
            <a-button
              type="link"
              size="small"
              danger
              :disabled="record.status === 'RUNNING'"
              @click="handleDelete(record)"
            >
              删除
            </a-button>
          </a-space>
        </template>
      </template>
    </a-table>
    <a-modal
      v-model:open="detailVisible"
      title="任务详情"
      :width="isMobile ? '100%' : 760"
      :footer="null"
    >
      <a-spin :spinning="detailLoading">
        <a-descriptions v-if="current" :column="1" bordered size="small">
          <a-descriptions-item label="任务名">{{ current.taskName }}</a-descriptions-item>
          <a-descriptions-item label="类型">{{ typeText(current.taskType) }}</a-descriptions-item>
          <a-descriptions-item label="标识">{{ current.taskKey || '-' }}</a-descriptions-item>
          <a-descriptions-item label="状态">
            <a-tag :color="statusColor(current.status)">{{ statusText(current.status) }}</a-tag>
          </a-descriptions-item>
          <a-descriptions-item label="描述">{{ current.description || '-' }}</a-descriptions-item>
          <a-descriptions-item label="耗时">{{ current.costMs == null ? '-' : `${current.costMs} ms` }}</a-descriptions-item>
          <a-descriptions-item label="创建人">{{ current.creator || '-' }}</a-descriptions-item>
          <a-descriptions-item label="追踪 ID">{{ current.requestId || '-' }}</a-descriptions-item>
          <a-descriptions-item label="开始时间">{{ formatTime(current.startTime) }}</a-descriptions-item>
          <a-descriptions-item label="结束时间">{{ formatTime(current.endTime) }}</a-descriptions-item>
          <a-descriptions-item label="创建时间">{{ formatTime(current.createTime) }}</a-descriptions-item>
          <a-descriptions-item label="任务内容">
            <pre class="json-block">{{ formatJson(current.content) }}</pre>
          </a-descriptions-item>
          <a-descriptions-item v-if="current.errorMsg" label="失败原因">
            <pre class="error-block">{{ current.errorMsg }}</pre>
          </a-descriptions-item>
        </a-descriptions>
      </a-spin>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { onMounted, onUnmounted, reactive, ref } from 'vue'
import { Modal, message } from 'ant-design-vue'
import dayjs from 'dayjs'
import { deleteTask, getTask, listTasks, retryTask, type JobTask } from '@/api/task'
import { useWindowSize } from '@/hooks/useWindowSize'

const { isMobile } = useWindowSize()
const loading = ref(false)
const records = ref<JobTask[]>([])
const detailVisible = ref(false)
const detailLoading = ref(false)
const current = ref<JobTask | null>(null)
const retryingId = ref<number | null>(null)
let timer: number | undefined

const filters = reactive({
  status: undefined as string | undefined,
  taskType: undefined as string | undefined,
  keyword: ''
})

const pagination = reactive({
  current: 1,
  pageSize: 20,
  total: 0,
  showSizeChanger: true,
  showTotal: (total: number) => `共 ${total} 条`
})

const columns = [
  { title: 'ID', dataIndex: 'id', key: 'id', width: 70 },
  { title: '任务名', dataIndex: 'taskName', key: 'taskName', width: 160 },
  { title: '类型', key: 'taskType', width: 90 },
  { title: '状态', key: 'status', width: 90 },
  { title: '耗时', key: 'costMs', width: 100 },
  { title: '开始时间', key: 'startTime', width: 170 },
  { title: '结束时间', key: 'endTime', width: 170 },
  { title: '描述', dataIndex: 'description', key: 'description', ellipsis: true },
  { title: '操作', key: 'action', width: 180 }
]

const mobileColumns = [
  { title: '任务', dataIndex: 'taskName', key: 'taskName', width: 120 },
  { title: '状态', key: 'status', width: 80 },
  { title: '耗时', key: 'costMs', width: 90 },
  { title: '操作', key: 'action', width: 150 }
]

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
  QUEUE: '队列',
  PROBE: '探活'
} as Record<string, string>)[taskType] || taskType

const formatTime = (value?: string) => (value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-')

const formatJson = (value?: string) => {
  if (!value) return '-'
  try {
    return JSON.stringify(JSON.parse(value), null, 2)
  } catch {
    return value
  }
}

/** 拉取当前页。轮询时静默失败，保留上一次表格数据。 */
const load = async (silent = false) => {
  if (!silent) loading.value = true
  try {
    const res = await listTasks({
      status: filters.status,
      taskType: filters.taskType,
      keyword: filters.keyword || undefined,
      current: pagination.current,
      size: pagination.pageSize
    }, silent)
    records.value = res.records
    pagination.total = res.total
  } catch {
    // 轮询失败时保留当前表格
  } finally {
    if (!silent) loading.value = false
  }
}

const handleSearch = () => {
  pagination.current = 1
  load(false)
}

const handleTableChange = (pag: { current?: number; pageSize?: number }) => {
  pagination.current = pag.current || 1
  pagination.pageSize = pag.pageSize || 20
  load(false)
}

const openDetail = async (id: number) => {
  detailVisible.value = true
  detailLoading.value = true
  current.value = null
  try {
    current.value = await getTask(id)
  } finally {
    detailLoading.value = false
  }
}

const handleRetry = async (id: number) => {
  retryingId.value = id
  try {
    await retryTask(id)
    message.info('请在任务中心查看执行情况')
    await load(false)
  } finally {
    retryingId.value = null
  }
}

const handleDelete = (record: JobTask) => {
  Modal.confirm({
    title: '删除任务',
    content: `确定删除「${record.taskName}」吗？`,
    onOk: async () => {
      await deleteTask(record.id)
      message.success('已删除')
      await load(false)
    }
  })
}

onMounted(() => {
  load(false)
  timer = window.setInterval(() => load(true), 5000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.json-block,
.error-block {
  max-height: 220px;
  overflow: auto;
  margin: 0;
  padding: 8px;
  border-radius: 4px;
  white-space: pre-wrap;
  word-break: break-all;
}

.json-block {
  background: #f5f5f5;
}

.error-block {
  background: #fff2f0;
  color: #cf1322;
}
</style>
