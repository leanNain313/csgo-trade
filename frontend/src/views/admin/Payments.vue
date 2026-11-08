<template>
  <div class="pay-admin">
    <div class="page-head">
      <div>
        <h2>支付管理</h2>
        <p>查看支付订单、发起退款、处理对账异常与维护支付宝渠道配置。密钥以密文形式保存在数据库，可在此页面维护，不会回显。</p>
      </div>
    </div>

    <a-tabs v-model:activeKey="activeTab" @change="handleTabChange">
      <a-tab-pane key="orders" tab="支付订单">
        <a-form layout="inline" class="filter-form" @finish="searchOrders">
          <a-form-item label="状态">
            <a-select v-model:value="orderFilters.status" allow-clear placeholder="全部状态" style="width: 140px">
              <a-select-option v-for="item in statusOptions" :key="item.value" :value="item.value">
                {{ item.label }}
              </a-select-option>
            </a-select>
          </a-form-item>
          <a-form-item label="关键字">
            <a-input v-model:value="orderFilters.keyword" allow-clear placeholder="订单号 / 用户 ID" style="width: 200px" />
          </a-form-item>
          <a-form-item>
            <a-button type="primary" html-type="submit">查询</a-button>
          </a-form-item>
        </a-form>

        <a-table
          :columns="orderColumns"
          :data-source="orders"
          :loading="ordersLoading"
          row-key="id"
          :pagination="orderPagination"
          :scroll="{ x: 1100 }"
          @change="handleOrderTableChange"
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'amount'">
              ¥{{ Number(record.amount).toFixed(2) }}
            </template>
            <template v-else-if="column.key === 'status'">
              <a-tag :color="orderStatusColor(record.status)">{{ record.statusText || record.status }}</a-tag>
            </template>
            <template v-else-if="column.key === 'action'">
              <a-space size="small">
                <a-button type="link" size="small" @click="openRefund(record)">退款</a-button>
                <a-button type="link" size="small" @click="showRefunds(record)">退款记录</a-button>
              </a-space>
            </template>
          </template>
        </a-table>
      </a-tab-pane>

      <a-tab-pane key="refundTasks" tab="待退款任务">
        <a-form layout="inline" class="filter-form" @finish="searchTasks">
          <a-form-item label="状态">
            <a-select v-model:value="taskFilters.status" allow-clear placeholder="全部状态" style="width: 140px">
              <a-select-option value="PENDING">待执行</a-select-option>
              <a-select-option value="PROCESSING">执行中</a-select-option>
              <a-select-option value="DONE">已完成</a-select-option>
              <a-select-option value="FAILED">失败</a-select-option>
            </a-select>
          </a-form-item>
          <a-form-item label="订单号">
            <a-input v-model:value="taskFilters.orderNo" allow-clear placeholder="订单号" style="width: 200px" />
          </a-form-item>
          <a-form-item>
            <a-button type="primary" html-type="submit">查询</a-button>
          </a-form-item>
        </a-form>
        <a-table
          :columns="taskColumns"
          :data-source="tasks"
          :loading="tasksLoading"
          row-key="id"
          :pagination="taskPagination"
          :scroll="{ x: 1000 }"
          @change="handleTaskTableChange"
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'refundAmount'">¥{{ Number(record.refundAmount).toFixed(2) }}</template>
            <template v-else-if="column.key === 'status'">
              <a-tag :color="taskStatusColor(record.status)">{{ taskStatusLabel(record.status) }}</a-tag>
            </template>
            <template v-else-if="column.key === 'action'">
              <a-button
                v-if="record.status === 'PENDING' || record.status === 'FAILED'"
                type="link"
                size="small"
                :loading="executingId === record.id"
                @click="handleExecute(record)"
              >
                立即执行
              </a-button>
              <span v-else class="muted">—</span>
            </template>
          </template>
        </a-table>
      </a-tab-pane>

      <a-tab-pane key="exceptions" tab="支付异常">
        <a-form layout="inline" class="filter-form" @finish="searchExceptions">
          <a-form-item label="状态">
            <a-select v-model:value="exceptionFilters.status" allow-clear placeholder="全部状态" style="width: 140px">
              <a-select-option value="OPEN">待处理</a-select-option>
              <a-select-option value="PROCESSING">处理中</a-select-option>
              <a-select-option value="RESOLVED">已解决</a-select-option>
              <a-select-option value="IGNORED">已忽略</a-select-option>
            </a-select>
          </a-form-item>
          <a-form-item label="订单号">
            <a-input v-model:value="exceptionFilters.orderNo" allow-clear placeholder="订单号" style="width: 200px" />
          </a-form-item>
          <a-form-item>
            <a-button type="primary" html-type="submit">查询</a-button>
          </a-form-item>
        </a-form>
        <a-table
          :columns="exceptionColumns"
          :data-source="exceptions"
          :loading="exceptionsLoading"
          row-key="id"
          :pagination="exceptionPagination"
          :scroll="{ x: 1100 }"
          @change="handleExceptionTableChange"
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'exceptionType'">
              <a-tag color="orange">{{ record.exceptionType }}</a-tag>
            </template>
            <template v-else-if="column.key === 'amount'">
              {{ record.expectedAmount ?? '—' }} / {{ record.actualAmount ?? '—' }}
            </template>
            <template v-else-if="column.key === 'status'">
              <a-tag :color="exceptionStatusColor(record.status)">{{ exceptionStatusLabel(record.status) }}</a-tag>
            </template>
            <template v-else-if="column.key === 'action'">
              <a-button
                v-if="record.status === 'OPEN' || record.status === 'PROCESSING'"
                type="link"
                size="small"
                @click="openResolve(record)"
              >
                处理
              </a-button>
              <span v-else class="muted">{{ record.resolution || '—' }}</span>
            </template>
          </template>
        </a-table>
      </a-tab-pane>

      <a-tab-pane key="channel" tab="渠道配置">
        <a-spin :spinning="channelLoading">
          <a-alert
            v-if="channel && channel.ready === false && (channel.readyBlockers?.length ?? 0) > 0"
            type="warning"
            show-icon
            message="当前还无法发起支付，请逐项处理："
            style="margin-bottom: 16px"
          >
            <template #description>
              <ul class="blocker-list">
                <li v-for="item in channel.readyBlockers" :key="item">{{ item }}</li>
              </ul>
            </template>
          </a-alert>
          <a-alert
            v-else-if="channel && channel.ready"
            type="success"
            show-icon
            message="支付已就绪，会员中心可以正常下单支付。"
            style="margin-bottom: 16px"
          />
          <a-alert
            v-if="channel && (channel.readyWarnings?.length ?? 0) > 0"
            type="warning"
            show-icon
            message="以下配置会影响支付体验，建议尽快替换："
            style="margin-bottom: 16px"
          >
            <template #description>
              <ul class="blocker-list">
                <li v-for="item in channel.readyWarnings" :key="item">{{ item }}</li>
              </ul>
            </template>
          </a-alert>
          <a-alert
            v-if="channel && channel.secretKeyConfigured === false"
            type="warning"
            show-icon
            message="主密钥不可用，暂时无法保存密钥：请配置环境变量 PAY_SECRET_KEY，或确保主密钥文件所在目录可写。"
            style="margin-bottom: 16px"
          />
          <a-alert
            v-else-if="channel && channel.keySource === 'ENVIRONMENT'"
            type="info"
            show-icon
            message="当前密钥来自部署环境变量。在下方粘贴密钥并保存后会改为使用库中密文，库中密文优先。"
            style="margin-bottom: 16px"
          />
          <a-form layout="vertical" class="channel-form" :model="channelForm">
            <a-form-item label="启用状态">
              <a-switch
                :checked="channelForm.enabled === 1"
                checked-children="已启用"
                un-checked-children="未启用"
                @change="(v: boolean) => (channelForm.enabled = v ? 1 : 0)"
              />
              <span class="switch-hint">必须打开并保存，会员中心才会显示「立即开通」入口</span>
            </a-form-item>
            <a-row :gutter="16">
              <a-col :span="12">
                <a-form-item label="运行环境" required>
                  <a-select v-model:value="channelForm.environment">
                    <a-select-option value="SANDBOX">沙箱 SANDBOX</a-select-option>
                    <a-select-option value="PRODUCTION">正式 PRODUCTION</a-select-option>
                  </a-select>
                </a-form-item>
              </a-col>
              <a-col :span="12">
                <a-form-item label="AppID" required>
                  <a-input v-model:value="channelForm.appId" placeholder="支付宝开放平台 AppID" />
                </a-form-item>
              </a-col>
            </a-row>
            <a-form-item label="网关地址" required>
              <a-input v-model:value="channelForm.gatewayUrl" placeholder="https://openapi-sandbox.dl.alipaydev.com/gateway.do" />
            </a-form-item>
            <a-form-item label="异步通知地址" required>
              <a-input v-model:value="channelForm.notifyUrl" placeholder="http(s)://你的域名/api/pay/notify/alipay" />
              <span class="field-hint">支付宝只要能公网访问到即可，http 或 https 都能保存</span>
            </a-form-item>
            <a-form-item label="同步回跳地址" required>
              <a-input v-model:value="channelForm.returnUrl" placeholder="https://你的前端域名/member" />
            </a-form-item>

            <a-divider orientation="left">密钥</a-divider>
            <a-alert
              type="info"
              show-icon
              :message="keyStatusText"
              style="margin-bottom: 16px"
            />
            <a-form-item :label="`应用私钥${channel?.privateKeyConfigured ? '（已配置，留空表示不修改）' : ''}`">
              <a-textarea
                v-model:value="channelForm.appPrivateKey"
                :rows="4"
                :placeholder="channel?.privateKeyConfigured ? '已保存密钥，如需更换请粘贴新私钥' : '粘贴应用私钥，可含 PEM 头尾'"
                :disabled="channelForm.clearKeys"
              />
            </a-form-item>
            <a-form-item :label="`支付宝公钥${channel?.publicKeyConfigured ? '（已配置，留空表示不修改）' : ''}`">
              <a-textarea
                v-model:value="channelForm.alipayPublicKey"
                :rows="4"
                :placeholder="channel?.publicKeyConfigured ? '已保存公钥，如需更换请粘贴新公钥' : '粘贴支付宝公钥，可含 PEM 头尾'"
                :disabled="channelForm.clearKeys"
              />
            </a-form-item>
            <a-form-item>
              <a-checkbox v-model:checked="channelForm.clearKeys">
                清空已保存的密钥，改为使用部署环境变量
              </a-checkbox>
            </a-form-item>

            <a-row :gutter="16">
              <a-col :span="8">
                <a-form-item label="签名算法">
                  <a-input v-model:value="channelForm.signType" disabled />
                </a-form-item>
              </a-col>
              <a-col :span="8">
                <a-form-item label="字符集">
                  <a-input v-model:value="channelForm.charset" disabled />
                </a-form-item>
              </a-col>
            </a-row>
            <a-button type="primary" :loading="channelSaving" @click="handleSaveChannel">保存配置</a-button>
          </a-form>
        </a-spin>
      </a-tab-pane>
    </a-tabs>

    <a-modal v-model:open="refundVisible" title="发起退款" :confirm-loading="refundSubmitting" @ok="handleApplyRefund">
      <a-form layout="vertical">
        <a-form-item label="订单号">
          <a-input :value="refundTarget?.orderNo" disabled />
        </a-form-item>
        <a-form-item :label="`退款金额（可退 ¥${refundTarget?.refundableAmount ?? refundTarget?.amount ?? 0}）`">
          <a-input-number v-model:value="refundForm.amount" :min="0.01" style="width: 100%" placeholder="留空表示退可退余额" />
        </a-form-item>
        <a-form-item label="退款原因">
          <a-textarea v-model:value="refundForm.reason" :rows="3" placeholder="请填写退款原因" />
        </a-form-item>
        <p class="muted">退款将写入待退款任务，由后台任务调用支付宝退款；同一订单累计退款不超过实付金额。</p>
      </a-form>
    </a-modal>

    <a-modal v-model:open="refundsVisible" title="退款流水" :footer="null" width="820px">
      <a-table :columns="refundColumns" :data-source="orderRefunds" row-key="id" size="small" :pagination="false">
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'amount'">¥{{ Number(record.amount).toFixed(2) }}</template>
          <template v-else-if="column.key === 'status'">
            <a-tag :color="refundStatusColor(record.status)">{{ refundStatusLabel(record.status) }}</a-tag>
          </template>
        </template>
      </a-table>
    </a-modal>

    <a-modal v-model:open="resolveVisible" title="处理支付异常" :confirm-loading="resolveSubmitting" @ok="handleResolve">
      <a-form layout="vertical">
        <a-form-item label="异常编号">
          <a-input :value="resolveTarget?.exceptionNo" disabled />
        </a-form-item>
        <a-form-item label="处理状态">
          <a-select v-model:value="resolveForm.status">
            <a-select-option value="PROCESSING">处理中</a-select-option>
            <a-select-option value="RESOLVED">已解决</a-select-option>
            <a-select-option value="IGNORED">已忽略</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item label="处理结论">
          <a-textarea v-model:value="resolveForm.resolution" :rows="3" placeholder="记录核对结果与处理方式" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref, computed } from 'vue'
import { message } from 'ant-design-vue'
import type { PayOrderVO } from '@/api/member'
import {
  applyRefund,
  executeRefundTask,
  fetchOrderRefunds,
  fetchPayChannel,
  pagePayExceptions,
  pagePayOrders,
  pageRefundTasks,
  resolvePayException,
  savePayChannel,
  type PayChannelConfigVO,
  type PayExceptionVO,
  type RefundRecordVO,
  type RefundTaskVO
} from '@/api/adminPay'

const activeTab = ref('orders')

const statusOptions = [
  { value: 'CREATED', label: '待支付' },
  { value: 'PAYING', label: '支付中' },
  { value: 'PAID', label: '已支付' },
  { value: 'CLOSED', label: '已关闭' },
  { value: 'PART_REFUNDED', label: '部分退款' },
  { value: 'REFUNDED', label: '已退款' }
]

const orderColumns = [
  { title: '订单号', dataIndex: 'orderNo', key: 'orderNo', width: 190 },
  { title: '用户', dataIndex: 'username', key: 'username', width: 120 },
  { title: '档位', dataIndex: 'planLevel', key: 'planLevel', width: 90 },
  { title: '月数', dataIndex: 'durationMonths', key: 'durationMonths', width: 70 },
  { title: '金额', key: 'amount', width: 100 },
  { title: '状态', key: 'status', width: 100 },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 170 },
  { title: '支付时间', dataIndex: 'paidTime', key: 'paidTime', width: 170 },
  { title: '操作', key: 'action', fixed: 'right' as const, width: 150 }
]

const taskColumns = [
  { title: '任务号', dataIndex: 'taskNo', key: 'taskNo', width: 190 },
  { title: '订单号', dataIndex: 'orderNo', key: 'orderNo', width: 190 },
  { title: '退款金额', key: 'refundAmount', width: 110 },
  { title: '状态', key: 'status', width: 100 },
  { title: '尝试次数', dataIndex: 'attemptCount', key: 'attemptCount', width: 100 },
  { title: '下次重试', dataIndex: 'nextRetryAt', key: 'nextRetryAt', width: 170 },
  { title: '最近错误', dataIndex: 'lastError', key: 'lastError', width: 220, ellipsis: true },
  { title: '操作', key: 'action', fixed: 'right' as const, width: 110 }
]

const exceptionColumns = [
  { title: '异常编号', dataIndex: 'exceptionNo', key: 'exceptionNo', width: 190 },
  { title: '订单号', dataIndex: 'orderNo', key: 'orderNo', width: 190 },
  { title: '类型', key: 'exceptionType', width: 160 },
  { title: '预期/实际', key: 'amount', width: 140 },
  { title: '状态', key: 'status', width: 100 },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 170 },
  { title: '处理', key: 'action', fixed: 'right' as const, width: 110 }
]

const refundColumns = [
  { title: '退款单号', dataIndex: 'refundNo', key: 'refundNo', width: 190 },
  { title: '金额', key: 'amount', width: 100 },
  { title: '状态', key: 'status', width: 110 },
  { title: '原因', dataIndex: 'reason', key: 'reason' },
  { title: '完成时间', dataIndex: 'completedAt', key: 'completedAt', width: 170 }
]

const orders = ref<PayOrderVO[]>([])
const ordersLoading = ref(false)
const orderFilters = reactive<{ status?: string; keyword?: string }>({})
const orderPagination = reactive({ current: 1, pageSize: 10, total: 0, showSizeChanger: true })

const tasks = ref<RefundTaskVO[]>([])
const tasksLoading = ref(false)
const executingId = ref<number | null>(null)
const taskFilters = reactive<{ status?: string; orderNo?: string }>({})
const taskPagination = reactive({ current: 1, pageSize: 10, total: 0, showSizeChanger: true })

const exceptions = ref<PayExceptionVO[]>([])
const exceptionsLoading = ref(false)
const exceptionFilters = reactive<{ status?: string; orderNo?: string }>({})
const exceptionPagination = reactive({ current: 1, pageSize: 10, total: 0, showSizeChanger: true })

const channel = ref<PayChannelConfigVO | null>(null)
const channelLoading = ref(false)
const channelSaving = ref(false)
const channelForm = reactive<Partial<PayChannelConfigVO> & { clearKeys?: boolean }>({
  environment: 'SANDBOX',
  appId: '',
  gatewayUrl: '',
  notifyUrl: '',
  returnUrl: '',
  signType: 'RSA2',
  charset: 'UTF-8',
  enabled: 0,
  appPrivateKey: '',
  alipayPublicKey: '',
  clearKeys: false
})

const keyStatusText = computed(() => {
  const source = channel.value?.keySource
  const map: Record<string, string> = {
    DATABASE: '当前私钥与公钥来自后台保存的密文（AES 加密存储，接口不回显内容）。',
    ENVIRONMENT: '当前私钥与公钥来自部署环境变量 ALIPAY_APP_PRIVATE_KEY / ALIPAY_PUBLIC_KEY。',
    MIXED: '当前私钥与公钥一部分来自后台保存的密文，一部分来自环境变量。',
    NONE: '私钥与公钥均未配置，在线支付不可用。'
  }
  return map[source || 'NONE'] || '私钥与公钥均未配置，在线支付不可用。'
})

const refundVisible = ref(false)
const refundSubmitting = ref(false)
const refundTarget = ref<PayOrderVO | null>(null)
const refundForm = reactive<{ amount?: number; reason?: string }>({})

const refundsVisible = ref(false)
const orderRefunds = ref<RefundRecordVO[]>([])

const resolveVisible = ref(false)
const resolveSubmitting = ref(false)
const resolveTarget = ref<PayExceptionVO | null>(null)
const resolveForm = reactive<{ status: string; resolution?: string }>({ status: 'RESOLVED' })

const orderStatusColor = (status: string) =>
  ({ CREATED: 'default', PAYING: 'processing', PAID: 'green', CLOSED: 'default', PART_REFUNDED: 'orange', REFUNDED: 'purple' })[status] || 'default'

const taskStatusLabel = (status: string) =>
  ({ PENDING: '待执行', PROCESSING: '执行中', DONE: '已完成', FAILED: '失败' })[status] || status
const taskStatusColor = (status: string) =>
  ({ PENDING: 'processing', PROCESSING: 'blue', DONE: 'green', FAILED: 'red' })[status] || 'default'

const exceptionStatusLabel = (status: string) =>
  ({ OPEN: '待处理', PROCESSING: '处理中', RESOLVED: '已解决', IGNORED: '已忽略' })[status] || status
const exceptionStatusColor = (status: string) =>
  ({ OPEN: 'red', PROCESSING: 'processing', RESOLVED: 'green', IGNORED: 'default' })[status] || 'default'

const refundStatusLabel = (status: string) =>
  ({ REQUESTED: '已请求', PROCESSING: '处理中', SUCCESS: '成功', FAILED: '失败' })[status] || status
const refundStatusColor = (status: string) =>
  ({ REQUESTED: 'processing', PROCESSING: 'blue', SUCCESS: 'green', FAILED: 'red' })[status] || 'default'

const loadOrders = async () => {
  ordersLoading.value = true
  try {
    const result = await pagePayOrders({
      current: orderPagination.current,
      size: orderPagination.pageSize,
      status: orderFilters.status,
      keyword: orderFilters.keyword
    })
    orders.value = result.records || []
    orderPagination.total = Number(result.total || 0)
  } finally {
    ordersLoading.value = false
  }
}

const searchOrders = () => {
  orderPagination.current = 1
  loadOrders()
}

const handleOrderTableChange = (pager: { current?: number; pageSize?: number }) => {
  orderPagination.current = pager.current || 1
  orderPagination.pageSize = pager.pageSize || 10
  loadOrders()
}

const loadTasks = async () => {
  tasksLoading.value = true
  try {
    const result = await pageRefundTasks({
      current: taskPagination.current,
      size: taskPagination.pageSize,
      status: taskFilters.status,
      orderNo: taskFilters.orderNo
    })
    tasks.value = result.records || []
    taskPagination.total = Number(result.total || 0)
  } finally {
    tasksLoading.value = false
  }
}

const searchTasks = () => {
  taskPagination.current = 1
  loadTasks()
}

const handleTaskTableChange = (pager: { current?: number; pageSize?: number }) => {
  taskPagination.current = pager.current || 1
  taskPagination.pageSize = pager.pageSize || 10
  loadTasks()
}

const loadExceptions = async () => {
  exceptionsLoading.value = true
  try {
    const result = await pagePayExceptions({
      current: exceptionPagination.current,
      size: exceptionPagination.pageSize,
      status: exceptionFilters.status,
      orderNo: exceptionFilters.orderNo
    })
    exceptions.value = result.records || []
    exceptionPagination.total = Number(result.total || 0)
  } finally {
    exceptionsLoading.value = false
  }
}

const searchExceptions = () => {
  exceptionPagination.current = 1
  loadExceptions()
}

const handleExceptionTableChange = (pager: { current?: number; pageSize?: number }) => {
  exceptionPagination.current = pager.current || 1
  exceptionPagination.pageSize = pager.pageSize || 10
  loadExceptions()
}

const loadChannel = async () => {
  channelLoading.value = true
  try {
    channel.value = await fetchPayChannel()
    Object.assign(channelForm, channel.value, {
      appPrivateKey: '',
      alipayPublicKey: '',
      clearKeys: false
    })
  } finally {
    channelLoading.value = false
  }
}

const handleTabChange = (key: string) => {
  if (key === 'refundTasks' && !tasks.value.length) loadTasks()
  if (key === 'exceptions' && !exceptions.value.length) loadExceptions()
  if (key === 'channel' && !channel.value) loadChannel()
}

const openRefund = (record: PayOrderVO) => {
  refundTarget.value = record
  refundForm.amount = undefined
  refundForm.reason = ''
  refundVisible.value = true
}

const handleApplyRefund = async () => {
  if (!refundTarget.value) return
  refundSubmitting.value = true
  try {
    await applyRefund({
      orderNo: refundTarget.value.orderNo,
      amount: refundForm.amount,
      reason: refundForm.reason
    })
    message.success('退款任务已创建')
    refundVisible.value = false
    await loadOrders()
  } finally {
    refundSubmitting.value = false
  }
}

const showRefunds = async (record: PayOrderVO) => {
  orderRefunds.value = await fetchOrderRefunds(record.orderNo)
  refundsVisible.value = true
}

const handleExecute = async (record: RefundTaskVO) => {
  executingId.value = record.id
  try {
    const result = await executeRefundTask(record.id)
    message.success(result || '已执行')
    await Promise.all([loadTasks(), loadOrders()])
  } finally {
    executingId.value = null
  }
}

const openResolve = (record: PayExceptionVO) => {
  resolveTarget.value = record
  resolveForm.status = 'RESOLVED'
  resolveForm.resolution = ''
  resolveVisible.value = true
}

const handleResolve = async () => {
  if (!resolveTarget.value) return
  resolveSubmitting.value = true
  try {
    await resolvePayException(resolveTarget.value.id, resolveForm.status, resolveForm.resolution)
    message.success('已记录处理结果')
    resolveVisible.value = false
    await loadExceptions()
  } finally {
    resolveSubmitting.value = false
  }
}

const handleSaveChannel = async () => {
  if (!channelForm.appId || !channelForm.gatewayUrl || !channelForm.notifyUrl || !channelForm.returnUrl) {
    message.warning('请完整填写 AppID、网关与回调地址')
    return
  }
  if (channel.value?.secretKeyConfigured === false && !channelForm.clearKeys
      && (channelForm.appPrivateKey || channelForm.alipayPublicKey)) {
    message.warning('主密钥不可用，暂时无法保存密钥')
    return
  }
  channelSaving.value = true
  try {
    channel.value = await savePayChannel(channelForm)
    Object.assign(channelForm, channel.value, {
      appPrivateKey: '',
      alipayPublicKey: '',
      clearKeys: false
    })
    if (channel.value?.ready) {
      message.success('配置已保存，支付已就绪')
    } else {
      message.warning('配置已保存，但支付仍不可用，请查看上方未满足项')
    }
  } finally {
    channelSaving.value = false
  }
}

onMounted(loadOrders)
</script>

<style scoped>
.pay-admin {
  padding: 4px;
}

.page-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 8px;
}

.page-head h2 {
  margin: 0;
  font-size: 20px;
}

.page-head p {
  margin: 4px 0 0;
  font-size: 13px;
  color: #64748b;
}

.filter-form {
  margin-bottom: 16px;
}

.channel-form {
  max-width: 880px;
}

.muted {
  color: #94a3b8;
}

.blocker-list {
  margin: 4px 0 0;
  padding-left: 20px;
  line-height: 1.9;
}

.switch-hint {
  margin-left: 12px;
  font-size: 12px;
  color: #94a3b8;
}

.field-hint {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  color: #94a3b8;
}
</style>
