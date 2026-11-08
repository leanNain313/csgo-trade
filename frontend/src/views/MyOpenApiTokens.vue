<template>
  <div class="my-token-page">
    <div class="page-head">
      <div>
        <h2 class="title">我的开放令牌</h2>
        <p class="subtitle">
          当前等级：{{ snapshot?.memberLevelName || '免费版' }}
          <template v-if="plan?.openApiEnabled === 1">
            ，每个令牌每分钟 {{ rateText(plan?.openApiRateLimitPerMinute) }}，可创建
            {{ limitText(plan?.openApiTokenLimit) }} 个令牌（限流由会员等级决定，不可自定义）
          </template>
        </p>
      </div>
      <a-button
        type="primary"
        :disabled="plan?.openApiEnabled !== 1"
        @click="openCreate"
      >
        新建令牌
      </a-button>
    </div>

    <div v-if="plan && plan.openApiEnabled !== 1" class="locked-card">
      <LockOutlined class="locked-icon" />
      <div>
        <h3>当前会员等级不支持开放接口</h3>
        <p>升级到 PLUS 或 PRO 后可创建令牌，按等级获得不同的令牌数量与每分钟调用额度。</p>
      </div>
      <a-button type="primary" @click="router.push('/member')">去升级</a-button>
    </div>

    <a-table
      :columns="columns"
      :data-source="tokens"
      :loading="loading"
      row-key="id"
      :pagination="pagination"
      :scroll="{ x: 820 }"
      @change="handleTableChange"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'tokenPrefix'">
          <span class="prefix">{{ record.tokenPrefix }}********</span>
        </template>
        <template v-else-if="column.key === 'status'">
          <a-switch
            :checked="record.status === 'ENABLED'"
            checked-children="启用"
            un-checked-children="停用"
            @change="(checked) => handleStatus(record, checked === true)"
          />
        </template>
        <template v-else-if="column.key === 'allowAllIp'">
          <a-switch
            :checked="record.allowAllIp === 1"
            checked-children="全开"
            un-checked-children="白名单"
            @change="(checked) => handleAllowAllIp(record, checked === true)"
          />
        </template>
        <template v-else-if="column.key === 'action'">
          <a-space>
            <a-button type="link" size="small" @click="selectToken(record)">白名单</a-button>
            <a-button type="link" size="small" @click="handleReset(record)">重置</a-button>
          </a-space>
        </template>
      </template>
    </a-table>

    <div v-if="activeToken" class="whitelist-block">
      <div class="whitelist-head">
        <h3>{{ activeToken.name }} 的 IP 白名单</h3>
        <div class="whitelist-actions">
          <a-button size="small" @click="openWhitelist">新增 IP</a-button>
          <a-button size="small" type="text" @click="activeToken = null">收起</a-button>
        </div>
      </div>
      <a-table
        :columns="whitelistColumns"
        :data-source="whitelist"
        :loading="whitelistLoading"
        row-key="id"
        size="small"
        :pagination="false"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'action'">
            <a-button type="link" size="small" danger @click="handleWhitelistDelete(record.id)">删除</a-button>
          </template>
        </template>
      </a-table>
      <a-empty v-if="!whitelistLoading && !whitelist.length" description="还没有 IP，未开启全 IP 开放时令牌无法调用" />
    </div>

    <a-modal v-model:open="createVisible" title="新建开放令牌" :confirm-loading="submitting" @ok="handleCreate">
      <a-form layout="vertical">
        <a-form-item label="调用方名称" required>
          <a-input v-model:value="createForm.name" maxlength="64" placeholder="例如：我的行情脚本" />
        </a-form-item>
        <a-form-item label="备注">
          <a-input v-model:value="createForm.remark" maxlength="200" />
        </a-form-item>
        <a-form-item label="全 IP 开放">
          <a-switch v-model:checked="createForm.allowAllIp" checked-children="是" un-checked-children="否" />
          <span class="form-hint">关闭后需在 IP 白名单中登记调用来源</span>
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal v-model:open="whitelistVisible" title="新增 IP 白名单" :confirm-loading="submitting" @ok="handleWhitelistCreate">
      <a-form layout="vertical">
        <a-form-item label="IP" required>
          <a-input v-model:value="whitelistForm.ip" placeholder="例如：1.2.3.4" />
        </a-form-item>
        <a-form-item label="备注">
          <a-input v-model:value="whitelistForm.remark" maxlength="200" />
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal v-model:open="plainVisible" title="请立即复制令牌" :footer="null" @cancel="plainToken = ''">
      <a-alert
        type="warning"
        show-icon
        message="关闭后无法再查看明文；未开启全 IP 开放且没有白名单 IP 时无法调用。"
        style="margin-bottom: 12px"
      />
      <a-input :value="plainToken" readonly />
      <a-button type="primary" style="margin-top: 12px" @click="handleCopy">复制</a-button>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { message, Modal } from 'ant-design-vue'
import { LockOutlined } from '@ant-design/icons-vue'
import {
  createMyIpWhitelist,
  createMyOpenApiToken,
  deleteMyIpWhitelist,
  pageMyIpWhitelist,
  pageMyOpenApiTokens,
  resetMyOpenApiToken,
  updateMyOpenApiTokenAllowAllIp,
  updateMyOpenApiTokenStatus,
  type OpenApiIpWhitelistVO,
  type OpenApiTokenVO
} from '@/api/openPlatform'
import { fetchMemberSnapshot, type MemberSnapshotVO } from '@/api/member'

const router = useRouter()
const loading = ref(false)
const submitting = ref(false)
const whitelistLoading = ref(false)
const tokens = ref<OpenApiTokenVO[]>([])
const whitelist = ref<OpenApiIpWhitelistVO[]>([])
const snapshot = ref<MemberSnapshotVO | null>(null)
const activeToken = ref<OpenApiTokenVO | null>(null)
const createVisible = ref(false)
const whitelistVisible = ref(false)
const plainVisible = ref(false)
const plainToken = ref('')
const createForm = reactive({ name: '', remark: '', allowAllIp: false })
const whitelistForm = reactive({ ip: '', remark: '' })
const pagination = reactive({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  showTotal: (total: number) => `共 ${total} 条`
})

const plan = computed(() => snapshot.value?.plan)

const columns = [
  { title: '调用方', dataIndex: 'name', key: 'name' },
  { title: '令牌前缀', key: 'tokenPrefix', width: 160 },
  { title: '状态', key: 'status', width: 120 },
  { title: '全 IP', key: 'allowAllIp', width: 120 },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 170 },
  { title: '操作', key: 'action', width: 150 }
]

const whitelistColumns = [
  { title: 'IP', dataIndex: 'ip', key: 'ip' },
  { title: '备注', dataIndex: 'remark', key: 'remark' },
  { title: '添加时间', dataIndex: 'createTime', key: 'createTime', width: 170 },
  { title: '操作', key: 'action', width: 90 }
]

const limitText = (limit?: number) => (limit === undefined || limit === null ? '—' : limit < 0 ? '不限' : `${limit}`)
const rateText = (rate?: number) =>
  rate === undefined || rate === null ? '—' : rate < 0 ? '跟随接口配置' : `${rate} 次`

const loadSnapshot = async () => {
  snapshot.value = await fetchMemberSnapshot()
}

const loadTokens = async () => {
  loading.value = true
  try {
    const result = await pageMyOpenApiTokens({
      current: pagination.current,
      size: pagination.pageSize
    })
    tokens.value = result.records || []
    pagination.total = Number(result.total || 0)
    if (activeToken.value) {
      activeToken.value = tokens.value.find((item) => item.id === activeToken.value?.id) || null
      if (activeToken.value) {
        await loadWhitelist(activeToken.value.id)
      }
    }
  } finally {
    loading.value = false
  }
}

const handleTableChange = (pager: { current?: number; pageSize?: number }) => {
  pagination.current = pager.current || 1
  pagination.pageSize = pager.pageSize || 10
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
    const created = await createMyOpenApiToken({
      name: createForm.name.trim(),
      remark: createForm.remark.trim() || undefined,
      allowAllIp: createForm.allowAllIp ? 1 : 0
    })
    createVisible.value = false
    showPlain(created.plainToken)
    await Promise.all([loadTokens(), loadSnapshot()])
  } finally {
    submitting.value = false
  }
}

const handleStatus = async (record: OpenApiTokenVO, checked: boolean) => {
  try {
    await updateMyOpenApiTokenStatus(record.id, checked ? 'ENABLED' : 'DISABLED')
    message.success(checked ? '已启用' : '已停用')
  } finally {
    loadTokens()
  }
}

const handleAllowAllIp = (record: OpenApiTokenVO, checked: boolean) => {
  const apply = async () => {
    try {
      await updateMyOpenApiTokenAllowAllIp(record.id, checked ? 1 : 0)
      message.success(checked ? '已开放全部 IP' : '已改为仅白名单 IP')
    } finally {
      loadTokens()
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

const handleReset = (record: OpenApiTokenVO) => {
  Modal.confirm({
    title: '重置令牌',
    content: `重置后「${record.name}」的旧令牌立即失效。`,
    onOk: async () => {
      const created = await resetMyOpenApiToken(record.id)
      showPlain(created.plainToken)
      loadTokens()
    }
  })
}

const selectToken = async (record: OpenApiTokenVO) => {
  activeToken.value = record
  await loadWhitelist(record.id)
}

const loadWhitelist = async (tokenId: number) => {
  whitelistLoading.value = true
  try {
    const result = await pageMyIpWhitelist({ current: 1, size: 100, tokenId })
    whitelist.value = result.records || []
  } finally {
    whitelistLoading.value = false
  }
}

const openWhitelist = () => {
  whitelistForm.ip = ''
  whitelistForm.remark = ''
  whitelistVisible.value = true
}

const handleWhitelistCreate = async () => {
  if (!activeToken.value) return
  if (!whitelistForm.ip.trim()) {
    message.warning('请填写 IP')
    return
  }
  submitting.value = true
  try {
    await createMyIpWhitelist({
      tokenId: activeToken.value.id,
      ip: whitelistForm.ip.trim(),
      remark: whitelistForm.remark.trim() || undefined
    })
    whitelistVisible.value = false
    message.success('已添加')
    await loadWhitelist(activeToken.value.id)
  } finally {
    submitting.value = false
  }
}

const handleWhitelistDelete = async (id: number) => {
  if (!activeToken.value) return
  await deleteMyIpWhitelist(id)
  message.success('已删除')
  await loadWhitelist(activeToken.value.id)
}

const handleCopy = async () => {
  try {
    await navigator.clipboard.writeText(plainToken.value)
    message.success('已复制')
  } catch {
    message.error('复制失败，请手动选择')
  }
}

onMounted(async () => {
  await loadSnapshot()
  await loadTokens()
})
</script>

<style scoped>
.my-token-page {
  padding: 4px;
}

.page-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
}

.subtitle {
  margin: 6px 0 0;
  font-size: 13px;
  color: #64748b;
}

.locked-card {
  display: flex;
  align-items: center;
  gap: 18px;
  padding: 20px 24px;
  margin-bottom: 16px;
  border-radius: 14px;
  border: 1px dashed rgba(212, 160, 23, 0.45);
  background: linear-gradient(135deg, rgba(255, 214, 102, 0.14), rgba(255, 255, 255, 0.9));
}

.locked-icon {
  font-size: 26px;
  color: #d4a017;
}

.locked-card h3 {
  margin: 0;
  font-size: 16px;
}

.locked-card p {
  margin: 4px 0 0;
  font-size: 13px;
  color: #64748b;
}

.prefix {
  font-family: 'SFMono-Regular', Consolas, monospace;
  letter-spacing: 0.04em;
}

.form-hint {
  margin-left: 8px;
  font-size: 12px;
  color: #94a3b8;
}

.whitelist-block {
  margin-top: 20px;
  padding: 16px 18px;
  border: 1px solid #e6ebf2;
  border-radius: 14px;
  background: #fff;
}

.whitelist-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.whitelist-head h3 {
  margin: 0;
  font-size: 15px;
}

.whitelist-actions {
  display: flex;
  gap: 8px;
}
</style>
