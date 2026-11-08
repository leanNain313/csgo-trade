<template>
  <div class="member-page">
    <a-spin :spinning="loading">
      <section class="member-hero">
        <div class="hero-glow" />
        <div class="hero-main">
          <div class="hero-badge" :class="badgeClass">{{ snapshot?.memberLevelName || '免费版' }}</div>
          <h1 class="hero-title">{{ snapshot?.username || '我的会员中心' }}</h1>
          <p class="hero-sub">{{ heroSub }}</p>
          <div class="hero-metrics">
            <div class="metric">
              <span class="metric-label">监控分组</span>
              <span class="metric-value">{{ displayLimit(usage?.monitorGroupUsed, usage?.monitorGroupLimit) }}</span>
            </div>
            <div class="metric">
              <span class="metric-label">监控饰品</span>
              <span class="metric-value">{{ displayLimit(usage?.monitorItemUsed, usage?.monitorItemLimit) }}</span>
            </div>
            <div class="metric">
              <span class="metric-label">开放令牌</span>
              <span class="metric-value">
                {{ usage?.openApiEnabled === 1 ? displayLimit(usage?.openApiTokenUsed, usage?.openApiTokenLimit) : '未开放' }}
              </span>
            </div>
            <div class="metric">
              <span class="metric-label">AI 次数</span>
              <span class="metric-value">{{ displayLimit(usage?.aiUsed, usage?.aiMonthlyLimit) }}</span>
            </div>
          </div>
        </div>
        <div class="hero-aside">
          <div class="aside-label">到期时间</div>
          <div class="aside-value">{{ expireText }}</div>
          <a-button class="aside-btn" size="small" @click="scrollToPlans">查看权益</a-button>
        </div>
      </section>

      <section id="plans" class="plans-section">
        <a-alert
          v-if="plansFallback"
          type="warning"
          show-icon
          class="plans-alert"
          message="未读到会员档位配置"
          description="请在数据库执行 backend/src/main/resources/sql/member_rbac.sql 初始化会员档位；下方展示的是系统默认三档，配置生效后会自动读取后台设置。"
        />
        <div class="section-head">
          <h2>选择适合你的方案</h2>
          <p>监控额度、开放接口与 AI 次数按等级划分，随时切换</p>
        </div>
        <div class="plan-grid">
          <article
            v-for="plan in plans"
            :key="plan.level"
            class="plan-card"
            :class="{ 'is-pro': plan.level === 'PRO', 'is-current': plan.level === snapshot?.memberLevel }"
          >
            <div v-if="plan.level === 'PRO'" class="plan-ribbon">推荐</div>
            <header class="plan-head">
              <div class="plan-name">{{ plan.levelName }}</div>
              <div class="plan-desc">{{ plan.description }}</div>
              <div class="plan-price">
                <span class="currency">¥</span>
                <span class="amount">{{ Number(plan.priceMonth) === 0 ? '0' : Number(plan.priceMonth) }}</span>
                <span class="unit">/ 月</span>
              </div>
            </header>
            <ul class="plan-features">
              <li>
                <CheckCircleFilled class="tick" />
                监控分组 <b>{{ limitText(plan.monitorGroupLimit) }}</b>
              </li>
              <li>
                <CheckCircleFilled class="tick" />
                监控饰品 <b>{{ limitText(plan.monitorItemLimit) }}</b> 件
              </li>
              <li>
                <CheckCircleFilled class="tick" />
                开放接口
                <b>{{ plan.openApiEnabled === 1 ? `${limitText(plan.openApiTokenLimit)} 个令牌` : '不可用' }}</b>
              </li>
              <li>
                <CheckCircleFilled class="tick" />
                令牌限流
                <b>{{ plan.openApiEnabled === 1 ? rateText(plan.openApiRateLimitPerMinute) : '—' }}</b>
              </li>
              <li>
                <CheckCircleFilled class="tick" />
                AI 次数 <b>{{ limitText(plan.aiMonthlyLimit) }}</b> / 月
              </li>
            </ul>
            <a-button
              block
              :type="plan.level === 'PRO' ? 'primary' : 'default'"
              :class="['plan-btn', { 'btn-pro': plan.level === 'PRO' }]"
              :disabled="plan.level === 'FREE'"
              @click="handleSubscribe(plan)"
            >
              {{ plan.level === 'FREE' ? '注册即享' : plan.level === snapshot?.memberLevel ? '续费' : '立即开通' }}
            </a-button>
            <p class="plan-tip">{{ planTip(plan) }}</p>
          </article>
        </div>
      </section>

      <section class="quota-section">
        <div class="section-head">
          <h2>我的额度用量</h2>
          <p>用量实时统计，超出上限时对应操作会被拦截</p>
        </div>
        <div class="quota-grid">
          <div class="quota-card">
            <div class="quota-head">
              <span>监控分组</span>
              <b>{{ displayLimit(usage?.monitorGroupUsed, usage?.monitorGroupLimit) }}</b>
            </div>
            <a-progress
              :percent="percent(usage?.monitorGroupUsed, usage?.monitorGroupLimit)"
              :show-info="false"
              stroke-color="#1677ff"
            />
          </div>
          <div class="quota-card">
            <div class="quota-head">
              <span>监控饰品</span>
              <b>{{ displayLimit(usage?.monitorItemUsed, usage?.monitorItemLimit) }}</b>
            </div>
            <a-progress
              :percent="percent(usage?.monitorItemUsed, usage?.monitorItemLimit)"
              :show-info="false"
              stroke-color="#13c2c2"
            />
          </div>
          <div class="quota-card">
            <div class="quota-head">
              <span>开放平台令牌</span>
              <b>{{ usage?.openApiEnabled === 1 ? displayLimit(usage?.openApiTokenUsed, usage?.openApiTokenLimit) : '未开放' }}</b>
            </div>
            <a-progress
              :percent="percent(usage?.openApiTokenUsed, usage?.openApiTokenLimit)"
              :show-info="false"
              stroke-color="#722ed1"
            />
          </div>
          <div class="quota-card">
            <div class="quota-head">
              <span>AI 本月次数（预留）</span>
              <b>{{ displayLimit(usage?.aiUsed, usage?.aiMonthlyLimit) }}</b>
            </div>
            <a-progress
              :percent="percent(usage?.aiUsed, usage?.aiMonthlyLimit)"
              :show-info="false"
              stroke-color="#faad14"
            />
          </div>
        </div>
      </section>

      <section class="redeem-section">
        <div class="redeem-card">
          <div class="redeem-copy">
            <h3>兑换码开通</h3>
            <p>粘贴管理员发放的会员兑换码，立即生效；同一等级会顺延到期时间。</p>
          </div>
          <div class="redeem-form">
            <a-input
              v-model:value="redeemCode"
              placeholder="CSGO-XXXX-XXXX"
              size="large"
              allow-clear
              @press-enter="handleRedeem"
            />
            <a-button type="primary" size="large" :loading="redeeming" @click="handleRedeem">立即兑换</a-button>
          </div>
        </div>
      </section>

      <section class="compare-section">
        <div class="section-head">
          <h2>权益对比</h2>
          <p>额度均可在后台按运营策略调整</p>
        </div>
        <div class="compare-table">
          <div class="compare-row compare-head">
            <div class="compare-cell">权益</div>
            <div v-for="plan in plans" :key="plan.level" class="compare-cell">{{ plan.levelName }}</div>
          </div>
          <div v-for="row in compareRows" :key="row.key" class="compare-row">
            <div class="compare-cell compare-label">{{ row.label }}</div>
            <div v-for="plan in plans" :key="plan.level" class="compare-cell">
              {{ row.render(plan) }}
            </div>
          </div>
        </div>
      </section>

      <a-modal
        v-model:open="payModalOpen"
        :title="payTarget ? `${isRenew ? '续费' : '开通'} ${payTarget.levelName}` : '开通会员'"
        :confirm-loading="paySubmitting"
        ok-text="去支付"
        cancel-text="取消"
        @ok="confirmSubscribe"
      >
        <div class="pay-modal">
          <div class="pay-modal-row">
            <span>购买时长</span>
            <a-input-number v-model:value="payMonths" :min="1" :max="12" addon-after="个月" />
          </div>
          <div class="pay-modal-row">
            <span>应付金额</span>
            <b class="pay-modal-amount">¥{{ payAmount }}</b>
          </div>
          <div v-if="isRenew && renewBaseText" class="pay-modal-row">
            <span>当前到期</span>
            <span>{{ renewBaseText }}</span>
          </div>
          <div v-if="renewPreviewText" class="pay-modal-row">
            <span>续费后到期</span>
            <b>{{ renewPreviewText }}</b>
          </div>
          <p class="pay-modal-tip">{{ payModalTip }}</p>
        </div>
      </a-modal>
    </a-spin>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { message } from 'ant-design-vue'
import { useRouter } from 'vue-router'
import { CheckCircleFilled } from '@ant-design/icons-vue'
import {
  createPayOrder,
  fetchMemberPlans,
  fetchMemberSnapshot,
  fetchPayReady,
  redeemMemberCode,
  type MemberPlanVO,
  type MemberSnapshotVO
} from '@/api/member'
import { setUser, getUser } from '@/utils/auth'

const router = useRouter()
const loading = ref(false)
const redeeming = ref(false)
const plans = ref<MemberPlanVO[]>([])
const snapshot = ref<MemberSnapshotVO | null>(null)
const redeemCode = ref('')
const plansFallback = ref(false)
const payReady = ref(false)
const payModalOpen = ref(false)
const paySubmitting = ref(false)
const payTarget = ref<MemberPlanVO | null>(null)
const payMonths = ref(1)

const payAmount = computed(() => {
  const price = Number(payTarget.value?.priceMonth ?? 0)
  return (price * (payMonths.value || 1)).toFixed(2)
})

/** 是否在为自己当前等级续费 */
const isRenew = computed(() => !!payTarget.value && payTarget.value.level === snapshot.value?.memberLevel)

/** 续费的起算时间：同等级未过期则在原到期时间上顺延，否则从现在起算 */
const renewBase = computed(() => {
  if (!isRenew.value) return null
  const expire = snapshot.value?.memberExpireTime
  if (!expire) return new Date()
  const expireAt = new Date(expire.replace(' ', 'T'))
  if (Number.isNaN(expireAt.getTime())) return new Date()
  return expireAt.getTime() > Date.now() ? expireAt : new Date()
})

const renewBaseText = computed(() => (renewBase.value ? formatDate(renewBase.value.toISOString()) : ''))

const renewPreviewText = computed(() => {
  if (!renewBase.value) return ''
  const next = new Date(renewBase.value.getTime() + (payMonths.value || 1) * 30 * 86400000)
  return formatDate(next.toISOString())
})

const payModalTip = computed(() =>
  isRenew.value
    ? '续费在同一档位上顺延到期时间，不会覆盖剩余天数；金额以服务端档位价格为准，支付结果以支付宝返回为准。'
    : '下单金额以服务端会员档位价格为准，支付结果以支付宝返回为准。'
)

const usage = computed(() => snapshot.value?.usage)

const badgeClass = computed(() => {
  const level = snapshot.value?.memberLevel
  if (level === 'PRO') return 'badge-pro'
  if (level === 'PLUS') return 'badge-plus'
  return 'badge-free'
})

const heroSub = computed(() => {
  const level = snapshot.value?.memberLevel
  if (level === 'PRO') return '专业版：监控不限量，开放接口更高频'
  if (level === 'PLUS') return '进阶版：更多监控额度与开放接口'
  return '免费版：体验基础监控，升级可解锁更多额度'
})

const expireText = computed(() => {
  const expire = snapshot.value?.memberExpireTime
  if (!expire) return '长期有效'
  if (snapshot.value?.expired) return '已到期'
  const days = Math.ceil((new Date(expire).getTime() - Date.now()) / 86400000)
  return `${formatDate(expire)}（剩 ${Math.max(days, 0)} 天）`
})

const compareRows = [
  {
    key: 'group',
    label: '监控分组',
    render: (plan: MemberPlanVO) => limitText(plan.monitorGroupLimit)
  },
  {
    key: 'item',
    label: '监控饰品',
    render: (plan: MemberPlanVO) => `${limitText(plan.monitorItemLimit)} 件`
  },
  {
    key: 'api',
    label: '开放接口',
    render: (plan: MemberPlanVO) => (plan.openApiEnabled === 1 ? '可用' : '不可用')
  },
  {
    key: 'token',
    label: '令牌数量',
    render: (plan: MemberPlanVO) => (plan.openApiEnabled === 1 ? limitText(plan.openApiTokenLimit) : '—')
  },
  {
    key: 'rate',
    label: '每令牌限流',
    render: (plan: MemberPlanVO) => (plan.openApiEnabled === 1 ? rateText(plan.openApiRateLimitPerMinute) : '—')
  },
  {
    key: 'ai',
    label: 'AI 次数 / 月',
    render: (plan: MemberPlanVO) => limitText(plan.aiMonthlyLimit)
  },
  {
    key: 'price',
    label: '价格',
    render: (plan: MemberPlanVO) => (Number(plan.priceMonth) === 0 ? '免费' : `¥${Number(plan.priceMonth)} / 月`)
  }
]

const limitText = (limit?: number) => {
  if (limit === undefined || limit === null) return '—'
  return limit < 0 ? '不限' : `${limit}`
}

const rateText = (rate?: number) => {
  if (rate === undefined || rate === null) return '—'
  return rate < 0 ? '跟随接口配置' : `${rate} 次 / 分钟`
}

const displayLimit = (used?: number, limit?: number) => {
  const usedValue = used ?? 0
  if (limit === undefined || limit === null) return `${usedValue}`
  return limit < 0 ? `${usedValue} / 不限` : `${usedValue} / ${limit}`
}

const percent = (used?: number, limit?: number) => {
  if (limit === undefined || limit === null || limit < 0) return used && used > 0 ? 12 : 0
  if (limit <= 0) return used && used > 0 ? 100 : 0
  return Math.min(Math.round(((used || 0) / limit) * 100), 100)
}

const formatDate = (value?: string | null) => {
  if (!value) return '—'
  const text = value.replace('T', ' ').replace('Z', '')
  return text.slice(0, 16)
}

/** 档位卡片底部的补充说明 */
const planTip = (plan: MemberPlanVO) => {
  if (plan.level === 'FREE') return '注册即享'
  if (!payReady.value) return '可用兑换码开通'
  if (plan.level === snapshot.value?.memberLevel) return '续费顺延到期时间'
  return '支持支付宝在线支付'
}

const scrollToPlans = () => {
  document.getElementById('plans')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

const syncLocalUser = () => {
  const cached = getUser()
  if (!cached || !snapshot.value) return
  setUser({
    ...cached,
    memberLevel: snapshot.value.memberLevel,
    memberExpireTime: snapshot.value.memberExpireTime,
    roles: snapshot.value.roles,
    permissions: snapshot.value.permissions
  })
}

const loadAll = async () => {
  loading.value = true
  try {
    const [planList, snap, ready] = await Promise.all([
      fetchMemberPlans().catch(() => [] as MemberPlanVO[]),
      fetchMemberSnapshot().catch(() => null),
      fetchPayReady().catch(() => ({ enabled: false }))
    ])
    plansFallback.value = !planList.length
    plans.value = planList.length ? planList : defaultPlans()
    snapshot.value = snap
    payReady.value = !!ready?.enabled
    syncLocalUser()
  } finally {
    loading.value = false
  }
}

/** 后端档位表未初始化时的兜底展示，与 member_rbac.sql 的种子数据一致 */
const defaultPlans = (): MemberPlanVO[] => [
  {
    level: 'FREE',
    levelName: '免费版',
    description: '体验基础监控，随用随走',
    priceMonth: 0,
    monitorGroupLimit: 3,
    monitorItemLimit: 20,
    openApiEnabled: 0,
    openApiTokenLimit: 0,
    openApiRateLimitPerMinute: 0,
    aiMonthlyLimit: 50
  },
  {
    level: 'PLUS',
    levelName: '进阶版',
    description: '更多监控额度与开放接口',
    priceMonth: 388,
    monitorGroupLimit: 10,
    monitorItemLimit: 200,
    openApiEnabled: 1,
    openApiTokenLimit: 3,
    openApiRateLimitPerMinute: 120,
    aiMonthlyLimit: 1000
  },
  {
    level: 'PRO',
    levelName: '专业版',
    description: '监控不限量，接口更高频',
    priceMonth: 888,
    monitorGroupLimit: -1,
    monitorItemLimit: 1000,
    openApiEnabled: 1,
    openApiTokenLimit: 10,
    openApiRateLimitPerMinute: 600,
    aiMonthlyLimit: 5000
  }
]

const handleSubscribe = (plan: MemberPlanVO) => {
  if (plan.level === 'FREE') {
    message.info('免费版注册即享，无需购买')
    return
  }
  if (!payReady.value) {
    message.info('在线支付暂未开放，请先用兑换码开通会员')
    return
  }
  payTarget.value = plan
  payMonths.value = 1
  payModalOpen.value = true
}

const confirmSubscribe = async () => {
  if (!payTarget.value) return
  paySubmitting.value = true
  try {
    const result = await createPayOrder(payTarget.value.level, payMonths.value || 1)
    // 收银台表单只在当前会话内传递，避免在多处重复渲染造成二次提交
    sessionStorage.setItem(`pay:form:${result.orderNo}`, result.payFormHtml)
    payModalOpen.value = false
    router.push(`/pay/${result.orderNo}`)
  } catch (error) {
    message.error((error as Error)?.message || '下单失败，请稍后重试')
  } finally {
    paySubmitting.value = false
  }
}

const handleRedeem = async () => {
  if (!redeemCode.value.trim()) {
    message.warning('请输入兑换码')
    return
  }
  redeeming.value = true
  try {
    const result = await redeemMemberCode(redeemCode.value.trim())
    message.success(result?.message || '兑换成功')
    redeemCode.value = ''
    await loadAll()
  } finally {
    redeeming.value = false
  }
}

onMounted(loadAll)
</script>

<style scoped>
.member-page {
  --ink: #0f172a;
  --muted: #64748b;
  --line: #e6ebf2;
  --brand: #1677ff;
  min-height: 100%;
  padding: 4px 4px 24px;
  color: var(--ink);
}

.member-hero {
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: stretch;
  justify-content: space-between;
  gap: 24px;
  padding: 28px 32px;
  border-radius: 18px;
  background: radial-gradient(circle at 12% 20%, rgba(22, 119, 255, 0.35), transparent 55%),
    linear-gradient(135deg, #0b1220 0%, #101826 60%, #0e1a2b 100%);
  color: #e8eef7;
  box-shadow: 0 18px 40px rgba(9, 20, 40, 0.28);
}

.hero-glow {
  position: absolute;
  right: -120px;
  top: -160px;
  width: 320px;
  height: 320px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(142, 201, 245, 0.35), transparent 65%);
  pointer-events: none;
}

.hero-main {
  position: relative;
  z-index: 1;
  min-width: 0;
}

.hero-badge {
  display: inline-block;
  padding: 2px 12px;
  border-radius: 999px;
  font-size: 12px;
  letter-spacing: 0.08em;
  border: 1px solid rgba(255, 255, 255, 0.28);
}

.badge-free {
  color: rgba(255, 255, 255, 0.8);
}

.badge-plus {
  color: #8ec9f5;
  border-color: rgba(142, 201, 245, 0.6);
  background: rgba(142, 201, 245, 0.12);
}

.badge-pro {
  color: #ffd666;
  border-color: rgba(255, 214, 102, 0.65);
  background: rgba(255, 214, 102, 0.14);
}

.hero-title {
  margin: 14px 0 6px;
  font-size: 28px;
  font-weight: 600;
  letter-spacing: -0.01em;
}

.hero-sub {
  margin: 0;
  color: rgba(232, 238, 247, 0.72);
  font-size: 14px;
}

.hero-metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-top: 22px;
}

.metric {
  padding: 10px 14px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(173, 208, 255, 0.14);
}

.metric-label {
  display: block;
  font-size: 12px;
  color: rgba(232, 238, 247, 0.6);
}

.metric-value {
  display: block;
  margin-top: 4px;
  font-size: 16px;
  font-weight: 600;
}

.hero-aside {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: flex-end;
  gap: 6px;
  min-width: 180px;
  text-align: right;
}

.aside-label {
  font-size: 12px;
  color: rgba(232, 238, 247, 0.6);
}

.aside-value {
  font-size: 15px;
  font-weight: 600;
}

.aside-btn {
  margin-top: 8px;
  background: rgba(255, 255, 255, 0.12);
  border-color: rgba(255, 255, 255, 0.24);
  color: #e8eef7;
}

.section-head {
  margin: 32px 0 16px;
}

.plans-alert {
  margin-top: 24px;
}

.section-head h2 {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
}

.section-head p {
  margin: 4px 0 0;
  font-size: 13px;
  color: var(--muted);
}

.plan-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.plan-card {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 24px 22px 18px;
  border-radius: 16px;
  border: 1px solid var(--line);
  background: #fff;
  transition: transform 0.22s ease, box-shadow 0.22s ease, border-color 0.22s ease;
}

.plan-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 16px 34px rgba(15, 23, 42, 0.12);
}

.plan-card.is-pro {
  border-color: rgba(212, 160, 23, 0.45);
  background: linear-gradient(180deg, #fffdf5 0%, #ffffff 42%);
  box-shadow: 0 14px 34px rgba(212, 160, 23, 0.16);
}

.plan-card.is-current {
  outline: 2px solid rgba(22, 119, 255, 0.45);
  outline-offset: 1px;
}

.plan-ribbon {
  position: absolute;
  top: 14px;
  right: 14px;
  padding: 2px 10px;
  font-size: 12px;
  border-radius: 999px;
  color: #7a5200;
  background: linear-gradient(135deg, #ffe7a3, #ffd666);
  border: 1px solid rgba(212, 160, 23, 0.4);
}

.plan-name {
  font-size: 18px;
  font-weight: 600;
}

.plan-desc {
  margin-top: 4px;
  min-height: 36px;
  font-size: 12px;
  color: var(--muted);
}

.plan-price {
  display: flex;
  align-items: baseline;
  gap: 2px;
  margin: 12px 0 4px;
}

.currency {
  font-size: 18px;
  color: #334155;
}

.amount {
  font-size: 38px;
  line-height: 1;
  font-weight: 700;
  letter-spacing: -0.02em;
}

.unit {
  font-size: 13px;
  color: var(--muted);
}

.plan-features {
  flex: 1;
  margin: 16px 0 18px;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 10px;
  font-size: 13px;
  color: #334155;
}

.plan-features li {
  display: flex;
  align-items: center;
  gap: 8px;
}

.plan-features b {
  color: var(--ink);
  font-weight: 600;
}

.tick {
  color: #16a34a;
  font-size: 14px;
}

.btn-pro {
  background: linear-gradient(135deg, #d4a017, #f6c453);
  border-color: transparent;
  color: #3b2a00;
  font-weight: 600;
}

.plan-btn {
  height: 38px;
  border-radius: 10px;
}

.plan-tip {
  margin: 8px 0 0;
  text-align: center;
  font-size: 12px;
  color: #94a3b8;
}

.quota-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.quota-card {
  padding: 16px 18px;
  border-radius: 14px;
  border: 1px solid var(--line);
  background: #fff;
}

.quota-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 8px;
  font-size: 13px;
  color: #334155;
}

.quota-head b {
  font-size: 14px;
  color: var(--ink);
}

.redeem-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  margin-top: 28px;
  padding: 22px 26px;
  border-radius: 16px;
  border: 1px dashed rgba(22, 119, 255, 0.35);
  background: linear-gradient(135deg, rgba(22, 119, 255, 0.06), rgba(19, 194, 194, 0.05));
}

.redeem-copy h3 {
  margin: 0;
  font-size: 16px;
}

.redeem-copy p {
  margin: 6px 0 0;
  font-size: 12px;
  color: var(--muted);
}

.redeem-form {
  display: flex;
  gap: 10px;
  min-width: 380px;
}

.compare-table {
  border: 1px solid var(--line);
  border-radius: 14px;
  overflow: hidden;
  background: #fff;
}

.compare-row {
  display: grid;
  grid-template-columns: 1.2fr repeat(3, 1fr);
  font-size: 13px;
}

.compare-row + .compare-row {
  border-top: 1px solid var(--line);
}

.compare-head {
  background: #f7f9fc;
  font-weight: 600;
}

.compare-cell {
  padding: 12px 16px;
  color: #334155;
}

.compare-label {
  color: var(--muted);
}

.pay-modal {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 4px 0;
}

.pay-modal-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 14px;
  color: #334155;
}

.pay-modal-amount {
  font-size: 20px;
  color: var(--ink);
}

.pay-modal-tip {
  margin: 0;
  font-size: 12px;
  line-height: 1.7;
  color: var(--muted);
}

@media (max-width: 992px) {
  .plan-grid {
    grid-template-columns: 1fr;
  }

  .hero-metrics {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .redeem-card {
    flex-direction: column;
    align-items: stretch;
  }

  .redeem-form {
    min-width: 0;
  }
}

@media (max-width: 768px) {
  .member-hero {
    flex-direction: column;
    padding: 22px;
  }

  .hero-aside {
    align-items: flex-start;
    text-align: left;
  }

  .quota-grid {
    grid-template-columns: 1fr;
  }

  .compare-table {
    overflow-x: auto;
  }

  .compare-row {
    min-width: 520px;
  }
}
</style>
