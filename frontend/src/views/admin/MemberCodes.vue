<template>
  <div class="codes-page">
    <div class="page-head">
      <div>
        <h2>兑换码管理</h2>
        <p>批量生成 PLUS / PRO 兑换码；明文仅在生成结果中展示，可复制后发放。</p>
      </div>
      <a-button type="primary" @click="openGenerate">批量生成</a-button>
    </div>

    <a-form layout="inline" class="filter-form" @finish="search">
      <a-form-item label="等级">
        <a-select v-model:value="filters.level" allow-clear placeholder="全部等级" style="width: 130px">
          <a-select-option value="PLUS">PLUS</a-select-option>
          <a-select-option value="PRO">PRO</a-select-option>
        </a-select>
      </a-form-item>
      <a-form-item label="状态">
        <a-select v-model:value="filters.status" allow-clear placeholder="全部状态" style="width: 130px">
          <a-select-option value="UNUSED">未使用</a-select-option>
          <a-select-option value="USED">已使用</a-select-option>
          <a-select-option value="DISABLED">已停用</a-select-option>
        </a-select>
      </a-form-item>
      <a-form-item label="关键字">
        <a-input v-model:value="filters.keyword" allow-clear placeholder="兑换码/批次号" style="width: 180px" />
      </a-form-item>
      <a-form-item>
        <a-space>
          <a-button type="primary" html-type="submit">查询</a-button>
          <a-button @click="copyVisible">复制本页未使用兑换码</a-button>
        </a-space>
      </a-form-item>
    </a-form>

    <a-table
      :columns="columns"
      :data-source="codes"
      :loading="loading"
      row-key="id"
      :pagination="pagination"
      :scroll="{ x: 1000 }"
      @change="handleTableChange"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'level'">
          <a-tag :color="record.level === 'PRO' ? 'gold' : 'blue'">{{ record.level }}</a-tag>
        </template>
        <template v-else-if="column.key === 'code'">
          <code class="code-text">{{ record.code }}</code>
        </template>
        <template v-else-if="column.key === 'status'">
          <a-tag :color="statusColor(record.status)">{{ statusLabel(record.status) }}</a-tag>
        </template>
        <template v-else-if="column.key === 'action'">
          <a-button v-if="record.status === 'UNUSED'" type="link" danger size="small" @click="handleDisable(record)">停用</a-button>
          <span v-else class="muted">—</span>
        </template>
      </template>
    </a-table>

    <a-modal v-model:open="generateVisible" title="批量生成兑换码" :confirm-loading="generating" @ok="handleGenerate">
      <a-form layout="vertical">
        <a-row :gutter="12">
          <a-col :span="12">
            <a-form-item label="会员等级" required>
              <a-select v-model:value="form.level">
                <a-select-option value="PLUS">PLUS 进阶版</a-select-option>
                <a-select-option value="PRO">PRO 专业版</a-select-option>
              </a-select>
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="时长（天）" required>
              <a-input-number v-model:value="form.durationDays" :min="1" :max="3650" style="width: 100%" />
            </a-form-item>
          </a-col>
        </a-row>
        <a-row :gutter="12">
          <a-col :span="12">
            <a-form-item label="生成数量" required>
              <a-input-number v-model:value="form.quantity" :min="1" :max="500" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="兑换码有效期">
              <a-date-picker
                v-model:value="expireDate"
                show-time
                value-format="YYYY-MM-DDTHH:mm:ss"
                style="width: 100%"
                placeholder="不设有效期"
              />
            </a-form-item>
          </a-col>
        </a-row>
        <a-form-item label="备注">
          <a-input v-model:value="form.remark" maxlength="200" />
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal v-model:open="resultVisible" title="兑换码已生成" :footer="null" width="640px">
      <a-alert
        type="warning"
        show-icon
        message="请立即复制并妥善保存；本弹窗关闭后可在列表查看，但请在发放时复制完整码。"
        style="margin-bottom: 12px"
      />
      <a-textarea :value="generatedCodes.map((item) => item.code).join('\n')" :rows="10" readonly />
      <a-space style="margin-top: 12px">
        <a-button type="primary" @click="copyGenerated">复制全部</a-button>
        <a-button @click="resultVisible = false">完成</a-button>
      </a-space>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { message, Modal } from 'ant-design-vue'
import {
  disableRedeemCode,
  generateRedeemCodes,
  pageRedeemCodes,
  type MemberRedeemCodeVO,
  type MemberRedeemGenerateDTO
} from '@/api/member'

const loading = ref(false)
const generating = ref(false)
const generateVisible = ref(false)
const resultVisible = ref(false)
const codes = ref<MemberRedeemCodeVO[]>([])
const generatedCodes = ref<MemberRedeemCodeVO[]>([])
const expireDate = ref<string>()
const filters = reactive<{ level?: string; status?: string; keyword?: string }>({})
const form = reactive<MemberRedeemGenerateDTO>({
  level: 'PLUS',
  durationDays: 30,
  quantity: 10,
  remark: ''
})
const pagination = reactive({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  showTotal: (total: number) => `共 ${total} 个`
})

const columns = [
  { title: '兑换码', dataIndex: 'code', key: 'code', width: 230 },
  { title: '等级', key: 'level', width: 90 },
  { title: '时长', dataIndex: 'durationDays', key: 'durationDays', width: 90, customRender: ({ text }: { text: number }) => `${text} 天` },
  { title: '状态', key: 'status', width: 100 },
  { title: '有效期至', dataIndex: 'expireTime', key: 'expireTime', width: 170 },
  { title: '使用者', dataIndex: 'usedByUsername', key: 'usedByUsername', width: 120 },
  { title: '使用时间', dataIndex: 'usedTime', key: 'usedTime', width: 170 },
  { title: '批次号', dataIndex: 'batchNo', key: 'batchNo', width: 140 },
  { title: '备注', dataIndex: 'remark', key: 'remark', width: 160 },
  { title: '操作', key: 'action', fixed: 'right' as const, width: 80 }
]

const loadData = async () => {
  loading.value = true
  try {
    const result = await pageRedeemCodes({
      current: pagination.current,
      size: pagination.pageSize,
      level: filters.level,
      status: filters.status,
      keyword: filters.keyword
    })
    codes.value = result.records || []
    pagination.total = Number(result.total || 0)
  } finally {
    loading.value = false
  }
}

const search = () => {
  pagination.current = 1
  loadData()
}

const handleTableChange = (pager: { current?: number; pageSize?: number }) => {
  pagination.current = pager.current || 1
  pagination.pageSize = pager.pageSize || 10
  loadData()
}

const openGenerate = () => {
  form.level = 'PLUS'
  form.durationDays = 30
  form.quantity = 10
  form.remark = ''
  expireDate.value = undefined
  generateVisible.value = true
}

const handleGenerate = async () => {
  if (!form.durationDays || !form.quantity) {
    message.warning('请填写时长和数量')
    return
  }
  generating.value = true
  try {
    generatedCodes.value = await generateRedeemCodes({ ...form, expireTime: expireDate.value || undefined })
    generateVisible.value = false
    resultVisible.value = true
    await loadData()
  } finally {
    generating.value = false
  }
}

const statusLabel = (status: string) => ({ UNUSED: '未使用', USED: '已使用', DISABLED: '已停用' })[status] || status
const statusColor = (status: string) => ({ UNUSED: 'green', USED: 'blue', DISABLED: 'default' })[status] || 'default'

const handleDisable = (record: MemberRedeemCodeVO) => {
  Modal.confirm({
    title: '确认停用兑换码',
    content: `停用后兑换码 ${record.code} 将无法使用。`,
    onOk: async () => {
      await disableRedeemCode(record.id)
      message.success('已停用')
      loadData()
    }
  })
}

const copyGenerated = async () => {
  await navigator.clipboard.writeText(generatedCodes.value.map((item) => item.code).join('\n'))
  message.success('已复制全部兑换码')
}

const copyVisible = async () => {
  const visible = codes.value.filter((item) => item.status === 'UNUSED').map((item) => item.code)
  if (!visible.length) {
    message.info('本页没有未使用的兑换码')
    return
  }
  await navigator.clipboard.writeText(visible.join('\n'))
  message.success(`已复制 ${visible.length} 个兑换码`)
}

onMounted(loadData)
</script>

<style scoped>
.codes-page {
  padding: 4px;
}

.page-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.page-head h2 {
  margin: 0;
  font-size: 20px;
}

.page-head p {
  margin: 6px 0 0;
  color: #64748b;
  font-size: 13px;
}

.filter-form {
  margin-bottom: 16px;
}

.code-text {
  color: #1d4ed8;
  font-family: 'SFMono-Regular', Consolas, monospace;
  white-space: nowrap;
}

.muted {
  color: #94a3b8;
}
</style>
