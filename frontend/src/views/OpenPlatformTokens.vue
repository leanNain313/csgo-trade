<template>
  <div>
    <a-form :layout="isMobile ? 'vertical' : 'inline'" style="margin-bottom: 16px">
      <a-form-item label="调用方">
        <a-input v-model:value="keyword" placeholder="名称" allow-clear :style="{ width: isMobile ? '100%' : '200px' }" />
      </a-form-item>
      <a-form-item>
        <a-button type="primary" :block="isMobile" @click="handleSearch">查询</a-button>
      </a-form-item>
      <a-form-item>
        <a-button :block="isMobile" @click="openCreate">新建令牌</a-button>
      </a-form-item>
    </a-form>
    <a-table
      :columns="isMobile ? mobileColumns : columns"
      :data-source="tokens"
      :loading="loading"
      row-key="id"
      :pagination="pagination"
      :scroll="isMobile ? { x: 860 } : undefined"
      @change="handleTableChange"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'tokenPrefix'">
          <span>{{ record.tokenPrefix }}********</span>
        </template>
        <template v-if="column.key === 'status'">
          <a-switch
            :checked="record.status === 'ENABLED'"
            checked-children="启用"
            un-checked-children="停用"
            @change="(checked) => handleStatus(record, checked === true)"
          />
        </template>
        <template v-if="column.key === 'allowAllIp'">
          <a-switch
            :checked="record.allowAllIp === 1"
            checked-children="全开"
            un-checked-children="白名单"
            @change="(checked) => handleAllowAllIp(record, checked === true)"
          />
        </template>
        <template v-if="column.key === 'action'">
          <a-button type="link" size="small" @click="handleReset(record)">重置</a-button>
        </template>
      </template>
    </a-table>
    <a-modal v-model:open="createVisible" title="新建令牌" :confirm-loading="submitting" @ok="handleCreate">
      <a-form layout="vertical">
        <a-form-item label="调用方名称" required>
          <a-input v-model:value="createForm.name" maxlength="64" />
        </a-form-item>
        <a-form-item label="备注">
          <a-input v-model:value="createForm.remark" maxlength="200" />
        </a-form-item>
        <a-form-item label="全 IP 开放">
          <a-switch v-model:checked="createForm.allowAllIp" checked-children="是" un-checked-children="否" />
        </a-form-item>
      </a-form>
    </a-modal>
    <a-modal v-model:open="plainVisible" title="请立即复制令牌" :footer="null" @cancel="plainToken = ''">
      <a-alert type="warning" show-icon message="关闭后无法再查看明文。未开启全 IP 开放、且未添加 IP 白名单的令牌不能调用。" style="margin-bottom: 12px" />
      <a-input :value="plainToken" readonly />
      <a-button type="primary" style="margin-top: 12px" @click="handleCopy">复制</a-button>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { Modal, message } from 'ant-design-vue'
import { useWindowSize } from '@/hooks/useWindowSize'
import {
  createOpenApiToken,
  pageOpenApiTokens,
  resetOpenApiToken,
  updateOpenApiTokenAllowAllIp,
  updateOpenApiTokenStatus,
  type OpenApiTokenVO
} from '@/api/openPlatform'

const { isMobile } = useWindowSize()
const loading = ref(false)
const submitting = ref(false)
const tokens = ref<OpenApiTokenVO[]>([])
const keyword = ref('')
const createVisible = ref(false)
const plainVisible = ref(false)
const plainToken = ref('')
const createForm = reactive({ name: '', remark: '', allowAllIp: false })
const pagination = reactive({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  showTotal: (total: number) => `共 ${total} 条`
})
const columns = [
  { title: '调用方', dataIndex: 'name', key: 'name' },
  { title: '令牌前缀', key: 'tokenPrefix', width: 160 },
  { title: '状态', key: 'status', width: 120 },
  { title: '全 IP', key: 'allowAllIp', width: 120 },
  { title: '备注', dataIndex: 'remark', key: 'remark', ellipsis: true },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 180 },
  { title: '操作', key: 'action', width: 90 }
]
const mobileColumns = [
  { title: '调用方', dataIndex: 'name', key: 'name', width: 120 },
  { title: '状态', key: 'status', width: 110 },
  { title: '全 IP', key: 'allowAllIp', width: 110 },
  { title: '操作', key: 'action', width: 80 }
]

const loadTokens = async () => {
  loading.value = true
  try {
    const result = await pageOpenApiTokens({
      current: pagination.current,
      size: pagination.pageSize,
      keyword: keyword.value || undefined
    })
    tokens.value = result.records
    pagination.total = result.total
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.current = 1
  loadTokens()
}

const handleTableChange = (pag: { current?: number; pageSize?: number }) => {
  pagination.current = pag.current || 1
  pagination.pageSize = pag.pageSize || 10
  loadTokens()
}

const openCreate = () => {
  createForm.name = ''
  createForm.remark = ''
  createForm.allowAllIp = false
  createVisible.value = true
}

const showPlain = (token: string) => {
  plainToken.value = token
  plainVisible.value = true
}

const handleCreate = async () => {
  if (!createForm.name.trim()) {
    message.warning('请填写调用方名称')
    return
  }
  submitting.value = true
  try {
    const created = await createOpenApiToken({
      name: createForm.name.trim(),
      remark: createForm.remark.trim() || undefined,
      allowAllIp: createForm.allowAllIp ? 1 : 0
    })
    createVisible.value = false
    showPlain(created.plainToken)
    handleSearch()
  } finally {
    submitting.value = false
  }
}

const handleAllowAllIp = (record: OpenApiTokenVO, checked: boolean) => {
  const apply = async () => {
    try {
      await updateOpenApiTokenAllowAllIp(record.id, checked ? 1 : 0)
      message.success(checked ? '已开放全部 IP' : '已改为仅白名单 IP')
      await loadTokens()
    } catch {
      await loadTokens()
    }
  }
  if (!checked) {
    apply()
    return
  }
  Modal.confirm({
    title: '开放全部 IP',
    content: `「${record.name}」将不再校验 IP 白名单，任意来源都可使用该令牌。`,
    onOk: apply
  })
}

const handleStatus = async (record: OpenApiTokenVO, checked: boolean) => {
  try {
    await updateOpenApiTokenStatus(record.id, checked ? 'ENABLED' : 'DISABLED')
    message.success(checked ? '已启用' : '已停用')
    loadTokens()
  } catch {
    loadTokens()
  }
}

const handleReset = (record: OpenApiTokenVO) => {
  Modal.confirm({
    title: '重置令牌',
    content: `重置后「${record.name}」的旧令牌立即失效。`,
    onOk: async () => {
      const created = await resetOpenApiToken(record.id)
      showPlain(created.plainToken)
      loadTokens()
    }
  })
}

const handleCopy = async () => {
  try {
    await navigator.clipboard.writeText(plainToken.value)
    message.success('已复制')
  } catch {
    message.error('复制失败，请手动选择')
  }
}

onMounted(loadTokens)
</script>
