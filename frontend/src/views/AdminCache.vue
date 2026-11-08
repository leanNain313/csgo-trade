<template>
  <div>
    <a-alert
      style="margin-bottom: 16px"
      type="warning"
      show-icon
      message="CSQAQ 接口调用前须绑定 IP 白名单"
      description="服务器或本地开发环境需先将当前出口 IP 绑定到 ApiToken，否则价格/饰品详情等接口会鉴权失败。非固定 IP 可点击下方按钮（30 秒限 1 次）。"
    />
    <a-space style="margin-bottom: 16px" wrap>
      <a-button :loading="bindingIp" @click="handleBindIp">绑定 CSQAQ 白名单 IP</a-button>
      <a-button type="primary" :loading="loading" @click="loadCacheStatus">刷新状态</a-button>
      <a-button :loading="actionLoading" @click="handleRefresh('all')">重建全部缓存</a-button>
      <a-button danger :loading="actionLoading" @click="handleClear('all')">清空全部缓存</a-button>
    </a-space>
    <a-table
      :columns="cacheColumns"
      :data-source="cacheList"
      :loading="loading"
      row-key="cacheType"
      :pagination="false"
      size="middle"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'loaded'">
          <a-tag :color="record.loaded ? 'green' : 'default'">{{ record.loaded ? '已加载' : '未加载' }}</a-tag>
        </template>
        <template v-if="column.key === 'action'">
          <a-space>
            <a-button type="link" size="small" @click="handleRefresh(record.cacheType)">重建</a-button>
            <a-button type="link" size="small" danger @click="handleClear(record.cacheType)">清空</a-button>
          </a-space>
        </template>
      </template>
    </a-table>
    <a-descriptions v-if="meta" title="目录缓存详情" bordered size="small" :column="isMobile ? 1 : 2" style="margin-top: 16px">
      <a-descriptions-item label="分类数量">{{ meta.categoryCount ?? '-' }}</a-descriptions-item>
      <a-descriptions-item label="饰品数量">{{ meta.marketCount ?? '-' }}</a-descriptions-item>
      <a-descriptions-item label="分类刷新时间">{{ meta.categoryRefreshedAt || '-' }}</a-descriptions-item>
      <a-descriptions-item label="饰品刷新时间">{{ meta.marketRefreshedAt || '-' }}</a-descriptions-item>
    </a-descriptions>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { Modal, message } from 'ant-design-vue'
import { bindCsqaqIp, clearCache, getCacheStatus, refreshCache } from '@/api/admin'
import type { CacheStatusVO, CatalogCacheMetaVO } from '@/types'
import { useWindowSize } from '@/hooks/useWindowSize'

const { isMobile } = useWindowSize()
const loading = ref(false)
const actionLoading = ref(false)
const bindingIp = ref(false)
const cacheList = ref<CacheStatusVO[]>([])
const meta = ref<CatalogCacheMetaVO | null>(null)

const cacheColumns = [
  { title: '类型', dataIndex: 'cacheType', key: 'cacheType', width: 100 },
  { title: '说明', dataIndex: 'description', key: 'description' },
  { title: 'Key', dataIndex: 'cacheKey', key: 'cacheKey', ellipsis: true },
  { title: '状态', key: 'loaded', width: 90 },
  { title: '条目数', dataIndex: 'itemCount', key: 'itemCount', width: 90 },
  { title: '上次刷新', dataIndex: 'lastRefreshAt', key: 'lastRefreshAt', width: 170 },
  { title: '操作', key: 'action', width: 140 }
]

const handleBindIp = async () => {
  bindingIp.value = true
  try {
    const res = await bindCsqaqIp()
    message.info('请在任务中心查看执行情况')
  } finally {
    bindingIp.value = false
  }
}

const loadCacheStatus = async () => {
  loading.value = true
  try {
    cacheList.value = await getCacheStatus()
  } finally {
    loading.value = false
  }
}

const handleRefresh = async (cacheType: string) => {
  actionLoading.value = true
  try {
    const res = await refreshCache(cacheType)
    message.success(res.message || '缓存已重建')
    if (res.meta) meta.value = res.meta
    await loadCacheStatus()
  } finally {
    actionLoading.value = false
  }
}

const handleClear = (cacheType: string) => {
  Modal.confirm({
    title: '确认清空缓存？',
    content: `将清空 ${cacheType} 相关 Redis 缓存`,
    onOk: async () => {
      actionLoading.value = true
      try {
        const res = await clearCache(cacheType)
        message.success(res.message)
        await loadCacheStatus()
      } finally {
        actionLoading.value = false
      }
    }
  })
}

onMounted(loadCacheStatus)
</script>
