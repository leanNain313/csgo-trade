<template>
  <div class="pay-page">
    <a-spin :spinning="loading">
      <section class="pay-card">
        <header class="pay-head">
          <div>
            <div class="pay-eyebrow">会员支付</div>
            <h1 class="pay-title">{{ order?.subject || '会员订单' }}</h1>
            <p class="pay-sub">订单号 {{ orderNo || '—' }}</p>
          </div>
          <div class="pay-amount">
            <span class="currency">¥</span>
            <span class="value">{{ order ? Number(order.amount).toFixed(2) : '—' }}</span>
          </div>
        </header>

        <div class="pay-status" :class="statusClass">
          <span class="dot" />
          <div class="status-text">
            <b>{{ order?.statusText || '加载中' }}</b>
            <span class="status-tip">{{ statusTip }}</span>
          </div>
          <a-tag v-if="pollingActive" color="processing">自动查询中</a-tag>
        </div>

        <div v-if="order" class="pay-meta">
          <div class="meta-item">
            <span class="meta-label">购买档位</span>
            <span class="meta-value">{{ order.planLevel }} · {{ order.durationMonths }} 个月</span>
          </div>
          <div class="meta-item">
            <span class="meta-label">创建时间</span>
            <span class="meta-value">{{ formatTime(order.createTime) }}</span>
          </div>
          <div class="meta-item">
            <span class="meta-label">支付截止</span>
            <span class="meta-value">{{ formatTime(order.expireTime) }}</span>
          </div>
          <div class="meta-item">
            <span class="meta-label">支付时间</span>
            <span class="meta-value">{{ formatTime(order.paidTime) }}</span>
          </div>
        </div>

        <div class="pay-actions">
          <a-button v-if="canPay" type="primary" size="large" @click="openCashier">前往支付宝支付</a-button>
          <a-button size="large" :loading="querying" @click="manualQuery">我已支付，立即查询</a-button>
          <a-button v-if="isClosed" size="large" @click="backToMember">重新选择档位</a-button>
          <a-button v-if="isPaid" type="primary" size="large" @click="backToMember">返回会员中心</a-button>
        </div>

        <p class="pay-note">
          支付结果以服务端向支付宝查询或支付宝异步通知为准，本页每 {{ POLL_INTERVAL / 1000 }} 秒自动刷新一次状态。
          如已完成支付但状态未更新，请点击「我已支付，立即查询」。
        </p>

        <div ref="formHost" class="pay-form-host" />
      </section>
    </a-spin>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { fetchPayOrder, syncPayOrder, type PayOrderVO } from '@/api/member'

const POLL_INTERVAL = 5000
/** 自动查询订单状态的轮询上限，避免页面长期占用请求 */
const MAX_POLLS = 60
/** 自动触发渠道查单的最小间隔，减少对支付宝的调用频率 */
const SYNC_INTERVAL = 30000

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const querying = ref(false)
const order = ref<PayOrderVO | null>(null)
const formHost = ref<HTMLElement | null>(null)

const orderNo = computed(() => {
  const fromQuery = route.query.out_trade_no
  if (typeof fromQuery === 'string' && fromQuery) return fromQuery
  const param = route.params.orderNo
  return typeof param === 'string' ? param : ''
})

const pollingActive = computed(() => order.value?.status === 'CREATED' || order.value?.status === 'PAYING')
const canPay = computed(() => pollingActive.value && !isExpired.value)
const isPaid = computed(() => order.value?.status === 'PAID')
const isClosed = computed(() => order.value?.status === 'CLOSED')
const isExpired = computed(() => {
  const expire = order.value?.expireTime
  return !!expire && new Date(expire.replace(' ', 'T')).getTime() < Date.now()
})

const statusClass = computed(() => {
  if (isPaid.value) return 'is-paid'
  if (isClosed.value) return 'is-closed'
  return 'is-pending'
})

const statusTip = computed(() => {
  if (!order.value) return ''
  if (isPaid.value) return '会员权益已开通，可返回会员中心查看'
  if (isClosed.value) return '订单已关闭，请重新下单'
  if (isExpired.value) return '订单已超时，请重新下单'
  return '完成支付后本页会自动更新状态'
})

const formatTime = (value?: string | null) => (value ? value.replace('T', ' ').slice(0, 19) : '—')

let pollTimer: number | undefined
let pollCount = 0
let lastSyncAt = 0

const stopPolling = () => {
  if (pollTimer) {
    window.clearInterval(pollTimer)
    pollTimer = undefined
  }
}

const refresh = async () => {
  if (!orderNo.value || querying.value) return
  querying.value = true
  try {
    order.value = await fetchPayOrder(orderNo.value)
    if (!pollingActive.value) stopPolling()
  } catch (error) {
    message.error((error as Error)?.message || '查询订单失败')
    stopPolling()
  } finally {
    querying.value = false
  }
}

const manualQuery = async () => {
  if (!orderNo.value) return
  querying.value = true
  try {
    order.value = await syncPayOrder(orderNo.value)
    lastSyncAt = Date.now()
    if (isPaid.value) {
      message.success('支付已确认，会员权益已开通')
      stopPolling()
    } else if (pollingActive.value) {
      message.info('暂未查询到支付成功，请稍后再试')
    }
  } catch (error) {
    message.error((error as Error)?.message || '主动查询失败')
  } finally {
    querying.value = false
  }
}

const autoSyncIfDue = async () => {
  if (!pollingActive.value) return
  if (Date.now() - lastSyncAt < SYNC_INTERVAL) return
  lastSyncAt = Date.now()
  try {
    order.value = await syncPayOrder(orderNo.value)
    if (!pollingActive.value) stopPolling()
  } catch {
    // 自动查单失败不打扰用户，下一轮轮询继续
  }
}

const startPolling = () => {
  stopPolling()
  pollCount = 0
  pollTimer = window.setInterval(async () => {
    pollCount += 1
    if (pollCount > MAX_POLLS) {
      stopPolling()
      return
    }
    await autoSyncIfDue()
    await refresh()
  }, POLL_INTERVAL)
}

const openCashier = () => {
  const host = formHost.value
  if (!host) return
  const form = host.querySelector('form')
  if (!form) {
    message.warning('支付表单已失效，请重新下单')
    return
  }
  form.submit()
}

const backToMember = () => router.push('/member')

const mountForm = () => {
  const key = `pay:form:${orderNo.value}`
  const html = sessionStorage.getItem(key)
  if (!html || !formHost.value) return
  // 表单里的自动提交脚本不会执行，由「前往支付宝支付」按钮手动提交
  formHost.value.innerHTML = html
  sessionStorage.removeItem(key)
}

onMounted(async () => {
  if (route.path === '/pay/return' && orderNo.value) {
    router.replace(`/pay/${orderNo.value}`)
  }
  loading.value = true
  await refresh()
  loading.value = false
  mountForm()
  startPolling()
})

onBeforeUnmount(stopPolling)
</script>

<style scoped>
.pay-page {
  --ink: #0f172a;
  --muted: #64748b;
  --line: #e6ebf2;
  max-width: 720px;
  margin: 24px auto 48px;
  padding: 0 4px;
  color: var(--ink);
}

.pay-card {
  padding: 28px 30px 24px;
  border-radius: 18px;
  border: 1px solid var(--line);
  background: #fff;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.08);
}

.pay-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.pay-eyebrow {
  font-size: 12px;
  letter-spacing: 0.12em;
  color: var(--muted);
  text-transform: uppercase;
}

.pay-title {
  margin: 6px 0 4px;
  font-size: 22px;
  font-weight: 600;
}

.pay-sub {
  margin: 0;
  font-size: 12px;
  color: var(--muted);
}

.pay-amount {
  display: flex;
  align-items: baseline;
  gap: 2px;
}

.pay-amount .currency {
  font-size: 18px;
  color: #334155;
}

.pay-amount .value {
  font-size: 34px;
  font-weight: 700;
  line-height: 1;
}

.pay-status {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 22px 0 18px;
  padding: 14px 18px;
  border-radius: 12px;
  border: 1px solid var(--line);
  background: #f8fafc;
}

.pay-status .dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #faad14;
}

.pay-status.is-paid .dot {
  background: #16a34a;
}

.pay-status.is-closed .dot {
  background: #94a3b8;
}

.status-text {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
  font-size: 14px;
}

.status-tip {
  font-size: 12px;
  color: var(--muted);
}

.pay-meta {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 22px;
}

.meta-item {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 14px;
  border-radius: 10px;
  background: #f8fafc;
  font-size: 13px;
}

.meta-label {
  color: var(--muted);
}

.meta-value {
  font-weight: 500;
}

.pay-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.pay-note {
  margin: 18px 0 0;
  font-size: 12px;
  line-height: 1.7;
  color: var(--muted);
}

.pay-form-host {
  display: none;
}

@media (max-width: 640px) {
  .pay-card {
    padding: 22px 18px;
  }

  .pay-meta {
    grid-template-columns: 1fr;
  }
}
</style>
