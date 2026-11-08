<template>
  <div class="profile-page">
    <div class="page-header">
      <div>
        <h1 class="page-title">个人中心</h1>
        <p class="page-subtitle">本金、剩余本金和目前总金额按库存实时计算，涨跌相对上一轮定时采样</p>
      </div>
    </div>

    <div class="ticker-card">
      <div class="ticker-head">
        <div>
          <div class="ticker-title">饰品涨跌</div>
          <div class="ticker-sub">{{ tickerHint }}</div>
        </div>
        <div class="ticker-meta">{{ snapshotText }}</div>
      </div>
      <div v-if="!priceChanges.length" class="ticker-empty">{{ emptyTickerText }}</div>
      <div v-else class="ticker-window">
        <div
          class="ticker-track"
          :class="{ scrolling: shouldScroll && !reduceMotion }"
          :style="trackStyle"
        >
          <div v-for="item in loopChanges" :key="item.key" class="ticker-row">
            <span class="ticker-name">{{ item.itemName }}</span>
            <span class="ticker-price">¥{{ money(item.price) }}</span>
            <span class="ticker-change" :style="{ color: changeColor(item.changeAmount) }">
              {{ signedMoney(item.changeAmount) }}
              <template v-if="item.changeRate != null">（{{ signedRate(item.changeRate) }}）</template>
              <span class="ticker-compare">较{{ item.compareText }}</span>
            </span>
          </div>
        </div>
      </div>
    </div>

    <a-spin :spinning="loading">
      <div class="capital-grid">
        <div class="capital-card">
          <div class="capital-label">本金</div>
          <div class="capital-value">¥{{ money(overview?.principal) }}</div>
          <div class="capital-foot">原始本金，可增加或减少</div>
          <div class="capital-actions">
            <a-button type="primary" size="small" @click="openAdjust('ADD')">增加</a-button>
            <a-button size="small" @click="openAdjust('SUB')">减少</a-button>
          </div>
        </div>
        <div class="capital-card">
          <div class="capital-label">剩余本金</div>
          <div class="capital-value" :style="{ color: amountColor(overview?.remainingPrincipal) }">
            ¥{{ money(overview?.remainingPrincipal) }}
          </div>
          <div class="capital-foot">本金 - 卖出净亏损 - 在库购入价</div>
        </div>
        <div class="capital-card">
          <div class="capital-label">目前总金额</div>
          <div class="capital-value">¥{{ money(overview?.totalAmount) }}</div>
          <div class="capital-foot">剩余本金 + 实时库存市值</div>
        </div>
      </div>

      <div class="split-line">
        <span>卖出净亏损 ¥{{ money(overview?.loss) }}（亏损单 ¥{{ money(overview?.realizedLoss) }}，盈利单 ¥{{ money(overview?.realizedProfit) }}）</span>
        <span>库存浮亏 ¥{{ money(overview?.floatingLoss) }}</span>
        <span>浮动盈利 ¥{{ money(overview?.floatingProfit) }}</span>
        <span>在库购入价 ¥{{ money(overview?.inventoryCost) }}</span>
        <span>实时库存市值 ¥{{ money(overview?.inventoryMarketValue) }}</span>
        <span>在库 {{ overview?.inventoryCount ?? 0 }} 件，{{ overview?.pricedCount ?? 0 }} 件有市价</span>
      </div>

      <div class="lower-grid">
        <div class="log-card">
          <div class="section-title">本金记录</div>
          <a-empty v-if="!overview?.principalLogs?.length" description="还没有本金变动" />
          <a-table
            v-else
            :columns="logColumns"
            :data-source="overview.principalLogs"
            :pagination="false"
            row-key="id"
            size="small"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'changeType'">
                {{ record.changeType === 'ADD' ? '增加' : '减少' }}
              </template>
              <template v-else-if="column.key === 'amount'">
                {{ record.changeType === 'ADD' ? '+' : '-' }}¥{{ money(record.amount) }}
              </template>
              <template v-else-if="column.key === 'principalAfter'">
                ¥{{ money(record.principalAfter) }}
              </template>
              <template v-else-if="column.key === 'createTime'">
                {{ record.createTime || '-' }}
              </template>
              <template v-else-if="column.key === 'remark'">
                {{ record.remark || '-' }}
              </template>
            </template>
          </a-table>
        </div>
        <div class="calendar-card">
          <UnrealizedCalendarPanel embedded />
        </div>
      </div>
    </a-spin>

    <a-modal
      v-model:open="adjustOpen"
      :title="adjustType === 'ADD' ? '增加本金' : '减少本金'"
      :confirm-loading="adjusting"
      ok-text="确认"
      cancel-text="取消"
      @ok="submitAdjust"
    >
      <a-form layout="vertical">
        <a-form-item label="金额" required>
          <a-input-number
            v-model:value="adjustAmount"
            :min="0.01"
            :precision="2"
            :step="100"
            style="width: 100%"
            placeholder="请输入金额"
          />
        </a-form-item>
        <a-form-item label="备注">
          <a-input v-model:value="adjustRemark" :maxlength="200" placeholder="可选" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { message } from 'ant-design-vue'
import dayjs from 'dayjs'
import UnrealizedCalendarPanel from '@/components/inventory/UnrealizedCalendarPanel.vue'
import { adjustPrincipal, getProfileOverview, type ProfileOverviewVO } from '@/api/profile'

const loading = ref(false)
const adjusting = ref(false)
const adjustOpen = ref(false)
const adjustType = ref<'ADD' | 'SUB'>('ADD')
const adjustAmount = ref<number>()
const adjustRemark = ref('')
const overview = ref<ProfileOverviewVO>()
const reduceMotion = ref(false)

const priceChanges = computed(() => overview.value?.priceChanges || [])
const shouldScroll = computed(() => priceChanges.value.length > 3)
const loopChanges = computed(() => {
  const rows = priceChanges.value.map((item, index) => ({ ...item, key: `${item.goodId}-${index}` }))
  if (!shouldScroll.value || reduceMotion.value) {
    return rows
  }
  return rows.concat(rows.map(item => ({ ...item, key: `${item.key}-copy` })))
})
const trackStyle = computed(() => {
  if (!shouldScroll.value || reduceMotion.value) return {}
  return { animationDuration: `${Math.max(priceChanges.value.length, 1) * 2.6}s` }
})

const tickerHint = computed(() => {
  const label = overview.value?.compareLabel || '上一小时'
  return `对比周期：${label}，跟随定时任务「库存饰品涨跌采样」`
})
const snapshotText = computed(() => {
  const time = overview.value?.snapshotTime
  if (!time) return '尚未采样'
  const parsed = dayjs(time)
  return parsed.isValid() ? `最近采样 ${parsed.format('MM-DD HH:mm')}` : `最近采样 ${time}`
})
const emptyTickerText = computed(() => {
  if (overview.value?.snapshotTime) {
    return '已完成一轮采样。下一轮会和这次比价，之后这里才会出现涨跌。'
  }
  return '还没有采样。定时任务默认每小时执行一次，连续两轮之后才会显示涨跌。'
})

const logColumns = [
  { title: '时间', key: 'createTime', dataIndex: 'createTime', width: 170 },
  { title: '类型', key: 'changeType', width: 72 },
  { title: '金额', key: 'amount', width: 120 },
  { title: '变动后本金', key: 'principalAfter', width: 130 },
  { title: '备注', key: 'remark' }
]

const money = (val?: number | null) => {
  if (val == null || Number.isNaN(Number(val))) return '0.00'
  return Number(val).toFixed(2)
}

const signedMoney = (val?: number | null) => {
  const num = Number(val || 0)
  return `${num > 0 ? '+' : ''}¥${num.toFixed(2)}`
}

const signedRate = (val?: number | null) => {
  const num = Number(val || 0)
  return `${num > 0 ? '+' : ''}${num.toFixed(2)}%`
}

const changeColor = (val?: number | null) => {
  const num = Number(val || 0)
  if (num > 0) return '#cf1322'
  if (num < 0) return '#3f8600'
  return '#8c8c8c'
}

const amountColor = (val?: number | null) => {
  if (val == null) return '#1a1a1a'
  return Number(val) < 0 ? '#3f8600' : '#1a1a1a'
}

const loadOverview = async () => {
  loading.value = true
  try {
    overview.value = await getProfileOverview()
  } finally {
    loading.value = false
  }
}

const openAdjust = (type: 'ADD' | 'SUB') => {
  adjustType.value = type
  adjustAmount.value = undefined
  adjustRemark.value = ''
  adjustOpen.value = true
}

const submitAdjust = async () => {
  if (adjustAmount.value == null || adjustAmount.value <= 0) {
    message.warning('请输入大于 0 的金额')
    return Promise.reject(new Error('金额无效'))
  }
  adjusting.value = true
  try {
    overview.value = await adjustPrincipal({
      changeType: adjustType.value,
      amount: adjustAmount.value,
      remark: adjustRemark.value.trim() || undefined
    })
    message.success(adjustType.value === 'ADD' ? '已增加本金' : '已减少本金')
    adjustOpen.value = false
  } finally {
    adjusting.value = false
  }
}

onMounted(() => {
  reduceMotion.value = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  loadOverview()
})
</script>

<style scoped>
.profile-page {
  margin: 0;
  padding: 24px 28px 40px;
  background: #f5f6f8;
  min-height: 100%;
}

.page-header {
  margin-bottom: 16px;
}

.page-title {
  margin: 0 0 6px;
  font-size: 22px;
  font-weight: 700;
  color: #1a1a1a;
}

.page-subtitle {
  margin: 0;
  color: #8c8c8c;
  font-size: 14px;
}

.ticker-card,
.capital-card,
.log-card,
.calendar-card {
  background: #fff;
  border: 1px solid #f0f0f0;
  border-radius: 12px;
}

.ticker-card {
  padding: 16px 18px 12px;
  margin-bottom: 16px;
}

.ticker-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
  margin-bottom: 10px;
}

.ticker-title,
.section-title,
.capital-label {
  font-weight: 600;
  color: #262626;
}

.ticker-sub,
.ticker-meta,
.capital-foot {
  color: #8c8c8c;
  font-size: 12px;
}

.ticker-window {
  height: 132px;
  overflow: hidden;
}

.ticker-track.scrolling {
  animation: ticker-up linear infinite;
}

.ticker-window:hover .ticker-track.scrolling {
  animation-play-state: paused;
}

.ticker-row {
  height: 44px;
  display: flex;
  align-items: center;
  gap: 16px;
  border-top: 1px solid #f5f5f5;
}

.ticker-name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #262626;
}

.ticker-price {
  color: #fa8c16;
  font-variant-numeric: tabular-nums;
}

.ticker-change {
  flex-shrink: 0;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.ticker-compare {
  margin-left: 8px;
  font-weight: 400;
  color: #8c8c8c;
}

.ticker-empty {
  color: #8c8c8c;
  padding: 18px 0 8px;
}

.capital-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

.capital-card {
  padding: 18px 18px 16px;
  min-height: 148px;
}

.capital-value {
  margin-top: 8px;
  font-size: 28px;
  font-weight: 700;
  line-height: 1.2;
  color: #1a1a1a;
  font-variant-numeric: tabular-nums;
}

.capital-foot {
  margin-top: 8px;
}

.capital-actions {
  display: flex;
  gap: 8px;
  margin-top: 14px;
}

.split-line {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 18px;
  margin: 14px 2px 16px;
  color: #595959;
  font-size: 13px;
}

.lower-grid {
  display: grid;
  grid-template-columns: 1.1fr 0.9fr;
  gap: 16px;
  align-items: start;
}

.log-card,
.calendar-card {
  padding: 16px 16px 12px;
}

.section-title {
  margin-bottom: 12px;
}

@keyframes ticker-up {
  from { transform: translateY(0); }
  to { transform: translateY(-50%); }
}

@media (prefers-reduced-motion: reduce) {
  .ticker-track.scrolling {
    animation: none;
  }

  .ticker-window {
    height: auto;
    max-height: 220px;
    overflow: auto;
  }
}

@media (max-width: 1100px) {
  .capital-grid,
  .lower-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .profile-page {
    padding: 16px;
  }

  .ticker-row {
    gap: 8px;
  }

  .ticker-compare {
    display: none;
  }

  .capital-value {
    font-size: 24px;
  }
}
</style>
