<template>
  <div>
    <a-alert type="info" show-icon message="未开启全 IP 开放、且未添加 IP 的令牌无法调用。已开启全 IP 开放的令牌不校验这里的名单。登记地址须和调用方实际来源 IP 一致。" style="margin-bottom: 16px" />
    <a-form :layout="isMobile ? 'vertical' : 'inline'" style="margin-bottom: 16px">
      <a-form-item label="令牌">
        <a-select
          v-model:value="tokenId"
          allow-clear
          placeholder="全部"
          :style="{ width: isMobile ? '100%' : '240px' }"
          :options="tokenOptions"
          @change="handleSearch"
        />
      </a-form-item>
      <a-form-item>
        <a-button type="primary" :block="isMobile" @click="openCreate">添加 IP</a-button>
      </a-form-item>
    </a-form>
    <a-table
      :columns="columns"
      :data-source="rows"
      :loading="loading"
      row-key="id"
      :pagination="pagination"
      :scroll="isMobile ? { x: 640 } : undefined"
      @change="handleTableChange"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'action'">
          <a-button type="link" danger size="small" @click="handleDelete(record)">删除</a-button>
        </template>
      </template>
    </a-table>
    <a-modal v-model:open="createVisible" title="添加 IP" :confirm-loading="submitting" @ok="handleCreate">
      <a-form layout="vertical">
        <a-form-item label="令牌" required>
          <a-select v-model:value="createForm.tokenId" placeholder="请选择令牌" :options="tokenOptions" />
        </a-form-item>
        <a-form-item label="IP" required>
          <a-input v-model:value="createForm.ip" placeholder="例如 203.0.113.10" />
        </a-form-item>
        <a-form-item label="备注">
          <a-input v-model:value="createForm.remark" maxlength="200" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { Modal, message } from 'ant-design-vue'
import { useWindowSize } from '@/hooks/useWindowSize'
import {
  createOpenApiIpWhitelist,
  deleteOpenApiIpWhitelist,
  pageOpenApiIpWhitelist,
  pageOpenApiTokens,
  type OpenApiIpWhitelistVO
} from '@/api/openPlatform'

const { isMobile } = useWindowSize()
const loading = ref(false)
const submitting = ref(false)
const rows = ref<OpenApiIpWhitelistVO[]>([])
const tokenId = ref<number | undefined>()
const tokenOptions = ref<{ label: string; value: number }[]>([])
const createVisible = ref(false)
const createForm = reactive({ tokenId: undefined as number | undefined, ip: '', remark: '' })
const pagination = reactive({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  showTotal: (total: number) => `共 ${total} 条`
})
const columns = [
  { title: '令牌', dataIndex: 'tokenName', key: 'tokenName', width: 160 },
  { title: 'IP', dataIndex: 'ip', key: 'ip', width: 180 },
  { title: '备注', dataIndex: 'remark', key: 'remark', ellipsis: true },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 180 },
  { title: '操作', key: 'action', width: 80 }
]

const loadTokenOptions = async () => {
  const result = await pageOpenApiTokens({ current: 1, size: 200 })
  tokenOptions.value = result.records.map((item) => ({
    label: `${item.name}（${item.tokenPrefix}）`,
    value: item.id
  }))
}

const loadRows = async () => {
  loading.value = true
  try {
    const result = await pageOpenApiIpWhitelist({
      current: pagination.current,
      size: pagination.pageSize,
      tokenId: tokenId.value
    })
    rows.value = result.records
    pagination.total = result.total
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.current = 1
  loadRows()
}

const handleTableChange = (pag: { current?: number; pageSize?: number }) => {
  pagination.current = pag.current || 1
  pagination.pageSize = pag.pageSize || 10
  loadRows()
}

const openCreate = () => {
  createForm.tokenId = tokenId.value
  createForm.ip = ''
  createForm.remark = ''
  createVisible.value = true
}

const handleCreate = async () => {
  if (!createForm.tokenId) {
    message.warning('请选择令牌')
    return
  }
  if (!createForm.ip.trim()) {
    message.warning('请填写 IP')
    return
  }
  submitting.value = true
  try {
    await createOpenApiIpWhitelist({
      tokenId: createForm.tokenId,
      ip: createForm.ip.trim(),
      remark: createForm.remark.trim() || undefined
    })
    createVisible.value = false
    message.success('已添加')
    handleSearch()
  } finally {
    submitting.value = false
  }
}

const handleDelete = (record: OpenApiIpWhitelistVO) => {
  Modal.confirm({
    title: '删除白名单',
    content: `删除后 ${record.ip} 将不能再使用该令牌调用。`,
    onOk: async () => {
      await deleteOpenApiIpWhitelist(record.id)
      message.success('已删除')
      loadRows()
    }
  })
}

onMounted(async () => {
  await loadTokenOptions()
  await loadRows()
})
</script>
