<template>
  <div>
    <a-alert
      type="info"
      show-icon
      style="margin-bottom: 16px"
      message="外部调用在请求头携带 X-Open-Token。令牌须启用；未开启全 IP 时，来源 IP 须在该令牌白名单内。限流按接口、按令牌单独计算。机器可读文档为 GET /api/open/docs，同样需要令牌，且只返回当前开放的接口。"
    />
    <a-spin :spinning="loading">
      <a-empty v-if="!loading && cards.length === 0" description="还没有开放接口" />
      <a-card
        v-for="item in cards"
        :id="cardId(item.path)"
        :key="item.path"
        class="api-card"
        :class="{ active: item.path === focusPath }"
      >
        <template #title>
          <a-tag color="blue">{{ item.httpMethod }}</a-tag>
          <span class="api-path">{{ item.path }}</span>
        </template>
        <template #extra>
          <a-tag :color="item.status === 'OPEN' ? 'green' : 'default'">{{ item.status === 'OPEN' ? '开放' : '关闭' }}</a-tag>
        </template>
        <h3>{{ item.name }}</h3>
        <p>{{ item.summary }}</p>
        <pre v-if="item.description" class="doc-pre">{{ item.description }}</pre>
        <h4>请求参数</h4>
        <a-table
          v-if="item.params.length > 0"
          :columns="paramColumns"
          :data-source="item.params"
          :pagination="false"
          size="small"
          row-key="name"
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'required'">
              {{ record.required ? '必填' : '可选' }}
            </template>
          </template>
        </a-table>
        <p v-else>无参数</p>
        <h4>响应说明</h4>
        <pre v-if="item.responseDoc" class="doc-pre">{{ item.responseDoc }}</pre>
        <p v-else>无</p>
        <h4>限流</h4>
        <p>每个令牌每分钟 {{ item.rateLimitPerMinute }} 次，按分钟平滑补充。</p>
        <h4>调用示例</h4>
        <pre class="doc-pre">{{ item.curl }}</pre>
        <a-button size="small" @click="handleCopy(item.curl)">复制示例</a-button>
      </a-card>
    </a-spin>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { message } from 'ant-design-vue'
import { listOpenApiEndpoints, type OpenApiEndpointVO } from '@/api/openPlatform'
import { buildOpenApiCurl, parseOpenApiParamDoc } from '@/utils/openApiDoc'

const route = useRoute()
const loading = ref(false)
const apis = ref<OpenApiEndpointVO[]>([])
const origin = window.location.origin
const focusPath = computed(() => typeof route.query.path === 'string' ? route.query.path : '')
const paramColumns = [
  { title: '参数', dataIndex: 'name', key: 'name', width: 140 },
  { title: '位置', dataIndex: 'in', key: 'in', width: 90 },
  { title: '类型', dataIndex: 'type', key: 'type', width: 100 },
  { title: '必填', key: 'required', width: 80 },
  { title: '说明', dataIndex: 'description', key: 'description' }
]
const cards = computed(() => apis.value.map((item) => {
  const params = parseOpenApiParamDoc(item.paramDoc)
  return {
    ...item,
    params,
    curl: buildOpenApiCurl(origin, item.httpMethod, item.path, params)
  }
}))

const cardId = (path: string) => `open-api-${encodeURIComponent(path)}`

const loadApis = async () => {
  loading.value = true
  try {
    apis.value = await listOpenApiEndpoints()
    if (focusPath.value) {
      await nextTick()
      document.getElementById(cardId(focusPath.value))?.scrollIntoView({ behavior: 'smooth', block: 'start' })
    }
  } finally {
    loading.value = false
  }
}

const handleCopy = async (text: string) => {
  try {
    await navigator.clipboard.writeText(text)
    message.success('已复制')
  } catch {
    message.error('复制失败，请手动选择')
  }
}

onMounted(loadApis)
</script>

<style scoped>
.api-card {
  margin-bottom: 16px;
}

.api-card.active {
  border-color: #1677ff;
}

.api-path {
  font-family: Consolas, monospace;
}

.doc-pre {
  white-space: pre-wrap;
  margin: 0 0 12px;
  padding: 12px;
  background: rgba(0, 0, 0, 0.04);
  border-radius: 6px;
}

h3,
h4 {
  margin-bottom: 8px;
}

h4 {
  margin-top: 16px;
}
</style>
