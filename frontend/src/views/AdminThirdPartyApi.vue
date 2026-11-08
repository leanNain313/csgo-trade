<template>
  <div>
    <a-form layout="inline" style="margin-bottom: 16px">
      <a-form-item label="类型">
        <a-select
          v-model:value="typeFilter"
          allow-clear
          placeholder="全部"
          style="width: 200px"
          :options="typeOptions"
        />
      </a-form-item>
    </a-form>
    <a-alert
      style="margin-bottom: 16px"
      type="info"
      show-icon
      message="第三方接口监控"
      description="按系统对接的每个接口探活，可用类型筛选。每小时只探查已开启的接口。关闭后不再定时探活，也不能手动测试。"
    />
    <a-table
      class="third-party-api-table"
      table-layout="fixed"
      :columns="columns"
      :data-source="filteredRows"
      :loading="loading"
      row-key="code"
      :pagination="false"
      :scroll="{ x: 1360 }"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'status'">
          <a-tag :color="statusColor(record.status)">{{ statusText(record.status) }}</a-tag>
        </template>
        <template v-else-if="column.key === 'latencyMs'">
          <span class="cell-ellipsis">{{ record.latencyMs == null ? '-' : `${record.latencyMs} ms` }}</span>
        </template>
        <template v-else-if="isEllipsisColumn(column.key)">
          <span v-if="!cellDisplayText(record, column.key)">-</span>
          <a-tooltip
            v-else
            :title="cellDisplayText(record, column.key)"
            :overlay-style="tooltipOverlayStyle"
          >
            <div class="cell-ellipsis">{{ cellDisplayText(record, column.key) }}</div>
          </a-tooltip>
        </template>
        <template v-else-if="column.key === 'enabled'">
          <a-switch
            :checked="record.enabled !== false"
            :loading="switchingCode === record.code"
            @change="(value: boolean) => handleToggle(record, value)"
          />
        </template>
        <template v-else-if="column.key === 'action'">
          <a-button
            type="primary"
            size="small"
            :disabled="record.enabled === false"
            :loading="testingCode === record.code"
            @click="handleTest(record.code)"
          >
            手动测试
          </a-button>
        </template>
      </template>
    </a-table>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { message } from 'ant-design-vue'
import { listThirdPartyApis, setThirdPartyApiEnabled, testThirdPartyApi, type ThirdPartyApiStatus } from '@/api/thirdPartyApi'

const loading = ref(false)
const testingCode = ref('')
const switchingCode = ref('')
const typeFilter = ref<string>()
const rows = ref<ThirdPartyApiStatus[]>([])
let timer = 0

const typeOptions = computed(() => {
  const labels = new Map<string, string>()
  for (const row of rows.value) {
    if (row.type && !labels.has(row.type)) {
      labels.set(row.type, row.typeName || row.type)
    }
  }
  return [...labels.entries()].map(([value, label]) => ({ value, label }))
})

const filteredRows = computed(() => {
  if (!typeFilter.value) return rows.value
  return rows.value.filter(row => row.type === typeFilter.value)
})

const columns = [
  { title: '类型', dataIndex: 'typeName', key: 'typeName', width: 140, ellipsis: true },
  { title: '名称', dataIndex: 'name', key: 'name', width: 180, ellipsis: true },
  { title: '地址', key: 'targetUrl', width: 220, ellipsis: true },
  { title: '状态', key: 'status', width: 100 },
  { title: '耗时', key: 'latencyMs', width: 110, ellipsis: true },
  { title: '最近探查', key: 'checkedAt', width: 180, ellipsis: true },
  { title: '说明', key: 'message', width: 200, ellipsis: true },
  { title: '探活', key: 'enabled', width: 90 },
  { title: '操作', key: 'action', width: 110 }
]

const ellipsisColumnKeys = new Set(['typeName', 'name', 'targetUrl', 'checkedAt', 'message'])

const tooltipOverlayStyle = {
  maxWidth: '480px',
  whiteSpace: 'pre-wrap',
  wordBreak: 'break-all'
}

const isEllipsisColumn = (key: string | undefined) => key != null && ellipsisColumnKeys.has(key)

const cellDisplayText = (record: ThirdPartyApiStatus, key: string | undefined) => {
  if (!key) return ''
  if (key === 'typeName') return record.typeName || record.type || ''
  if (key === 'name') return record.name || ''
  if (key === 'targetUrl') return record.targetUrl || ''
  if (key === 'checkedAt') return record.checkedAt || ''
  if (key === 'message') return record.message || ''
  return ''
}

const statusText = (status: string) => ({
  UP: '可用',
  DOWN: '不可用',
  UNKNOWN: '未探查'
} as Record<string, string>)[status] || status

const statusColor = (status: string) => ({
  UP: 'green',
  DOWN: 'red',
  UNKNOWN: 'default'
} as Record<string, string>)[status] || 'default'

const load = async (silent: boolean) => {
  if (!silent) loading.value = true
  try {
    rows.value = await listThirdPartyApis(silent)
  } finally {
    if (!silent) loading.value = false
  }
}

const handleToggle = async (record: ThirdPartyApiStatus, enabled: boolean) => {
  switchingCode.value = record.code
  try {
    await setThirdPartyApiEnabled(record.code, enabled)
    record.enabled = enabled
    message.success(enabled ? '探活已开启' : '探活已关闭')
  } finally {
    switchingCode.value = ''
  }
}

const handleTest = async (code: string) => {
  testingCode.value = code
  try {
    await testThirdPartyApi(code)
    message.info('请在任务中心查看执行情况')
  } finally {
    testingCode.value = ''
  }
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
.third-party-api-table :deep(.ant-table-cell) {
  white-space: nowrap;
}

.cell-ellipsis {
  display: block;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  cursor: default;
}
</style>
