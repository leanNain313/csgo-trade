<template>
  <div>
    <a-alert
      type="info"
      show-icon
      message="以路径作为唯一标识。开关和限流保存后立即作用于外部调用。应用启动时会补齐代码里新增的接口，不会覆盖已有的开放状态、限流和文档。"
      style="margin-bottom: 16px"
    />
    <a-table
      :columns="isMobile ? mobileColumns : columns"
      :data-source="apis"
      :loading="loading"
      row-key="path"
      :pagination="false"
      :scroll="isMobile ? { x: 720 } : undefined"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'httpMethod'">
          <a-tag color="blue">{{ record.httpMethod }}</a-tag>
        </template>
        <template v-if="column.key === 'path'">
          <span class="api-path">{{ record.path }}</span>
        </template>
        <template v-if="column.key === 'status'">
          <a-switch
            :checked="record.status === 'OPEN'"
            checked-children="开放"
            un-checked-children="关闭"
            @change="(checked) => handleStatus(record, checked === true)"
          />
        </template>
        <template v-if="column.key === 'rate'">
          <span>{{ record.rateLimitPerMinute }} 次/分钟</span>
        </template>
        <template v-if="column.key === 'action'">
          <a-button type="link" size="small" @click="openRate(record)">限流</a-button>
          <a-button type="link" size="small" @click="openDoc(record)">文档</a-button>
          <a-button type="link" size="small" @click="openPreview(record)">查看</a-button>
        </template>
      </template>
    </a-table>
    <a-modal v-model:open="rateVisible" title="编辑限流" :confirm-loading="rateSubmitting" @ok="handleSaveRate">
      <p>{{ rateForm.name }}</p>
      <p class="api-path">{{ rateForm.path }}</p>
      <a-form layout="vertical">
        <a-form-item label="每个令牌每分钟最多调用次数" required>
          <a-input-number v-model:value="rateForm.rateLimitPerMinute" :min="1" :max="100000" :precision="0" style="width: 100%" />
        </a-form-item>
      </a-form>
      <p class="hint">按令牌和本接口单独计数，令牌按分钟平滑补充。修改后下一笔调用按新额度计算。</p>
    </a-modal>
    <a-modal
      v-model:open="docVisible"
      title="编辑接口文档"
      :width="isMobile ? '100%' : 920"
      :confirm-loading="docSubmitting"
      @ok="handleSaveDoc"
    >
      <a-form layout="vertical">
        <a-form-item label="路径">
          <a-input :value="docForm.path" disabled />
        </a-form-item>
        <a-form-item label="名称" required>
          <a-input v-model:value="docForm.name" maxlength="64" />
        </a-form-item>
        <a-form-item label="摘要" required>
          <a-input v-model:value="docForm.summary" maxlength="500" />
        </a-form-item>
        <a-form-item label="说明">
          <a-textarea v-model:value="docForm.description" :rows="4" maxlength="4000" />
        </a-form-item>
        <a-form-item label="请求参数">
          <div v-for="(item, index) in docForm.params" :key="index" class="param-row">
            <a-input v-model:value="item.name" placeholder="参数名" />
            <a-input v-model:value="item.in" placeholder="位置" />
            <a-input v-model:value="item.type" placeholder="类型" />
            <a-switch v-model:checked="item.required" checked-children="必填" un-checked-children="可选" />
            <a-input v-model:value="item.description" placeholder="说明" />
            <a-button type="link" danger @click="removeParam(index)">删除</a-button>
          </div>
          <a-button @click="addParam">添加参数</a-button>
        </a-form-item>
        <a-form-item label="响应说明">
          <a-textarea v-model:value="docForm.responseDoc" :rows="4" maxlength="8000" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Modal, message } from 'ant-design-vue'
import { useWindowSize } from '@/hooks/useWindowSize'
import {
  listOpenApiEndpoints,
  updateOpenApiEndpointDoc,
  updateOpenApiEndpointRateLimit,
  updateOpenApiEndpointStatus,
  type OpenApiEndpointVO,
  type OpenApiParamDoc
} from '@/api/openPlatform'
import { parseOpenApiParamDoc } from '@/utils/openApiDoc'

const router = useRouter()
const { isMobile } = useWindowSize()
const loading = ref(false)
const rateSubmitting = ref(false)
const docSubmitting = ref(false)
const apis = ref<OpenApiEndpointVO[]>([])
const rateVisible = ref(false)
const docVisible = ref(false)
const rateForm = reactive({ path: '', name: '', rateLimitPerMinute: 60 })
const docForm = reactive({
  path: '',
  name: '',
  summary: '',
  description: '',
  responseDoc: '',
  params: [] as OpenApiParamDoc[]
})
const columns = [
  { title: '名称', dataIndex: 'name', key: 'name', width: 160 },
  { title: '方法', key: 'httpMethod', width: 90 },
  { title: '路径', key: 'path', dataIndex: 'path', ellipsis: true },
  { title: '状态', key: 'status', width: 110 },
  { title: '限流', key: 'rate', width: 120 },
  { title: '更新时间', dataIndex: 'updateTime', key: 'updateTime', width: 180 },
  { title: '操作', key: 'action', width: 200 }
]
const mobileColumns = [
  { title: '名称', dataIndex: 'name', key: 'name', width: 140 },
  { title: '状态', key: 'status', width: 110 },
  { title: '操作', key: 'action', width: 180 }
]

const loadApis = async () => {
  loading.value = true
  try {
    apis.value = await listOpenApiEndpoints()
  } finally {
    loading.value = false
  }
}

const handleStatus = (record: OpenApiEndpointVO, checked: boolean) => {
  const apply = async () => {
    try {
      await updateOpenApiEndpointStatus({ path: record.path, status: checked ? 'OPEN' : 'CLOSED' })
      message.success(checked ? '已开放' : '已关闭')
      await loadApis()
    } catch {
      await loadApis()
    }
  }
  if (checked) {
    apply()
    return
  }
  Modal.confirm({
    title: '关闭接口',
    content: `关闭后外部将不能调用「${record.name}」。`,
    onOk: apply
  })
}

const openRate = (record: OpenApiEndpointVO) => {
  rateForm.path = record.path
  rateForm.name = record.name
  rateForm.rateLimitPerMinute = record.rateLimitPerMinute
  rateVisible.value = true
}

const handleSaveRate = async () => {
  if (!rateForm.rateLimitPerMinute || rateForm.rateLimitPerMinute < 1) {
    message.warning('请填写每分钟限流次数')
    return
  }
  rateSubmitting.value = true
  try {
    await updateOpenApiEndpointRateLimit({
      path: rateForm.path,
      rateLimitPerMinute: rateForm.rateLimitPerMinute
    })
    message.success('限流已更新')
    rateVisible.value = false
    await loadApis()
  } finally {
    rateSubmitting.value = false
  }
}

const openDoc = (record: OpenApiEndpointVO) => {
  docForm.path = record.path
  docForm.name = record.name
  docForm.summary = record.summary
  docForm.description = record.description || ''
  docForm.responseDoc = record.responseDoc || ''
  docForm.params = parseOpenApiParamDoc(record.paramDoc).map((item) => ({ ...item }))
  docVisible.value = true
}

const addParam = () => {
  docForm.params.push({ name: '', in: 'query', type: 'string', required: false, description: '' })
}

const removeParam = (index: number) => {
  docForm.params.splice(index, 1)
}

const handleSaveDoc = async () => {
  if (!docForm.name.trim() || !docForm.summary.trim()) {
    message.warning('请填写名称和摘要')
    return
  }
  if (docForm.params.some((item) => !item.name.trim())) {
    message.warning('请填写参数名或删除空参数')
    return
  }
  docSubmitting.value = true
  try {
    await updateOpenApiEndpointDoc({
      path: docForm.path,
      name: docForm.name.trim(),
      summary: docForm.summary.trim(),
      description: docForm.description.trim() || undefined,
      responseDoc: docForm.responseDoc.trim() || undefined,
      paramDoc: JSON.stringify(docForm.params.map((item) => ({
        name: item.name.trim(),
        in: item.in?.trim() || 'query',
        type: item.type?.trim() || 'string',
        required: item.required === true,
        description: item.description?.trim() || ''
      })))
    })
    message.success('文档已更新')
    docVisible.value = false
    await loadApis()
  } finally {
    docSubmitting.value = false
  }
}

const openPreview = (record: OpenApiEndpointVO) => {
  router.push({ path: '/open-platform/docs', query: { path: record.path } })
}

onMounted(loadApis)
</script>

<style scoped>
.api-path {
  font-family: Consolas, monospace;
}

.hint {
  color: rgba(0, 0, 0, 0.45);
  margin-bottom: 0;
}

.param-row {
  display: grid;
  grid-template-columns: 1.1fr 0.7fr 0.7fr 88px 1.6fr auto;
  gap: 8px;
  margin-bottom: 8px;
  align-items: center;
}

@media (max-width: 768px) {
  .param-row {
    grid-template-columns: 1fr;
  }
}
</style>
