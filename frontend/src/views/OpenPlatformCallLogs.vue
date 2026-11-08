<template>
  <div>
    <a-form :layout="isMobile ? 'vertical' : 'inline'" style="margin-bottom: 16px">
      <a-form-item label="令牌">
        <a-select
          v-model:value="filters.tokenId"
          allow-clear
          placeholder="全部"
          :style="{ width: isMobile ? '100%' : '220px' }"
          :options="tokenOptions"
        />
      </a-form-item>
      <a-form-item label="接口">
        <a-select
          v-model:value="filters.apiName"
          allow-clear
          placeholder="全部"
          :style="{ width: isMobile ? '100%' : '180px' }"
        >
          <a-select-option value="查询大盘 K 线">查询大盘 K 线</a-select-option>
          <a-select-option value="获取单品 K 线">获取单品 K 线</a-select-option>
          <a-select-option value="获取饰品目录">获取饰品目录</a-select-option>
        </a-select>
      </a-form-item>
      <a-form-item label="状态">
        <a-select
          v-model:value="filters.status"
          allow-clear
          placeholder="全部"
          :style="{ width: isMobile ? '100%' : '120px' }"
        >
          <a-select-option value="SUCCESS">成功</a-select-option>
          <a-select-option value="FAIL">失败</a-select-option>
        </a-select>
      </a-form-item>
      <a-form-item label="日期">
        <a-range-picker v-model:value="dateRange" format="YYYY-MM-DD" :style="{ width: isMobile ? '100%' : 'auto' }" />
      </a-form-item>
      <a-form-item>
        <a-button type="primary" :block="isMobile" @click="handleSearch">查询</a-button>
      </a-form-item>
    </a-form>
    <a-table
      :columns="isMobile ? mobileColumns : columns"
      :data-source="logs"
      :loading="loading"
      row-key="id"
      :pagination="pagination"
      :scroll="isMobile ? { x: 860 } : undefined"
      @change="handleTableChange"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'status'">
          <a-tag :color="record.status === 'SUCCESS' ? 'green' : 'red'">
            {{ record.status === 'SUCCESS' ? '成功' : '失败' }}
          </a-tag>
        </template>
        <template v-if="column.key === 'costMs'">
          <span>{{ record.costMs }}ms</span>
        </template>
        <template v-if="column.key === 'action'">
          <a-button type="link" size="small" @click="handleViewDetail(record)">详情</a-button>
        </template>
      </template>
    </a-table>
    <a-modal v-model:open="detailVisible" title="调用日志详情" :width="isMobile ? '100%' : 760" :footer="null">
      <a-descriptions v-if="currentLog" :column="1" bordered>
        <a-descriptions-item label="接口名称">{{ currentLog.apiName }}</a-descriptions-item>
        <a-descriptions-item label="令牌">{{ currentLog.tokenName || '-' }}</a-descriptions-item>
        <a-descriptions-item label="请求 IP">{{ currentLog.ip }}</a-descriptions-item>
        <a-descriptions-item label="路由">{{ currentLog.route }}</a-descriptions-item>
        <a-descriptions-item label="HTTP 状态">{{ currentLog.httpStatus }}</a-descriptions-item>
        <a-descriptions-item label="状态">{{ currentLog.status === 'SUCCESS' ? '成功' : '失败' }}</a-descriptions-item>
        <a-descriptions-item label="响应耗时">{{ currentLog.costMs }}ms</a-descriptions-item>
        <a-descriptions-item label="请求时间">{{ currentLog.createTime }}</a-descriptions-item>
        <a-descriptions-item label="请求参数">
          <pre class="log-pre">{{ formatJson(currentLog.params) }}</pre>
        </a-descriptions-item>
        <a-descriptions-item v-if="currentLog.errorMsg" label="失败原因">
          <pre class="log-pre log-pre-error">{{ currentLog.errorMsg }}</pre>
        </a-descriptions-item>
      </a-descriptions>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import type { Dayjs } from 'dayjs'
import { useWindowSize } from '@/hooks/useWindowSize'
import { pageOpenApiCallLogs, pageOpenApiTokens, type OpenApiCallLogVO } from '@/api/openPlatform'

const { isMobile } = useWindowSize()
const loading = ref(false)
const logs = ref<OpenApiCallLogVO[]>([])
const dateRange = ref<[Dayjs, Dayjs] | undefined>()
const detailVisible = ref(false)
const currentLog = ref<OpenApiCallLogVO | null>(null)
const tokenOptions = ref<{ label: string; value: number }[]>([])
const filters = reactive({
  tokenId: undefined as number | undefined,
  apiName: undefined as string | undefined,
  status: undefined as string | undefined
})
const pagination = reactive({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  showTotal: (total: number) => `共 ${total} 条`
})
const columns = [
  { title: '接口名称', dataIndex: 'apiName', key: 'apiName', width: 140 },
  { title: '令牌', dataIndex: 'tokenName', key: 'tokenName', width: 120 },
  { title: '请求 IP', dataIndex: 'ip', key: 'ip', width: 140 },
  { title: '路由', dataIndex: 'route', key: 'route', ellipsis: true },
  { title: '状态', key: 'status', width: 80 },
  { title: '响应耗时', key: 'costMs', width: 100 },
  { title: '请求时间', dataIndex: 'createTime', key: 'createTime', width: 180 },
  { title: '操作', key: 'action', width: 80 }
]
const mobileColumns = [
  { title: '接口', dataIndex: 'apiName', key: 'apiName', width: 120 },
  { title: '状态', key: 'status', width: 70 },
  { title: '时间', dataIndex: 'createTime', key: 'createTime', width: 160 },
  { title: '详情', key: 'action', width: 70 }
]

const loadLogs = async () => {
  loading.value = true
  try {
    const params: {
      current: number
      size: number
      tokenId?: number
      apiName?: string
      status?: string
      startDate?: string
      endDate?: string
    } = {
      current: pagination.current,
      size: pagination.pageSize,
      tokenId: filters.tokenId,
      apiName: filters.apiName,
      status: filters.status
    }
    if (dateRange.value) {
      params.startDate = dateRange.value[0].format('YYYY-MM-DD')
      params.endDate = dateRange.value[1].format('YYYY-MM-DD')
    }
    const result = await pageOpenApiCallLogs(params)
    logs.value = result.records
    pagination.total = result.total
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.current = 1
  loadLogs()
}

const handleTableChange = (pag: { current?: number; pageSize?: number }) => {
  pagination.current = pag.current || 1
  pagination.pageSize = pag.pageSize || 10
  loadLogs()
}

const handleViewDetail = (log: OpenApiCallLogVO) => {
  currentLog.value = log
  detailVisible.value = true
}

const formatJson = (str?: string) => {
  if (!str) return ''
  try {
    return JSON.stringify(JSON.parse(str), null, 2)
  } catch {
    return str
  }
}

onMounted(async () => {
  const tokens = await pageOpenApiTokens({ current: 1, size: 200 })
  tokenOptions.value = tokens.records.map((item) => ({
    label: item.name,
    value: item.id
  }))
  await loadLogs()
})
</script>

<style scoped>
.log-pre {
  max-height: 200px;
  overflow: auto;
  background: #f5f5f5;
  padding: 8px;
  border-radius: 4px;
  margin: 0;
}
.log-pre-error {
  background: #fff2f0;
  color: #cf1322;
}
</style>
