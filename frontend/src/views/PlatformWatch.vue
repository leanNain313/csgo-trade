<template>
  <div>
    <a-form layout="inline" class="filters">
      <a-form-item label="用户">
        <a-select
          v-model:value="filters.userId"
          allow-clear
          placeholder="全部用户"
          style="width: 160px"
          :options="userOptions"
        />
      </a-form-item>
      <a-form-item label="名称">
        <a-input v-model:value="filters.keyword" allow-clear placeholder="中文名或英文名" style="width: 200px" />
      </a-form-item>
      <a-form-item label="分类">
        <a-cascader
          v-model:value="categoryPath"
          :options="categoryCascaderOptions"
          allow-clear
          change-on-select
          placeholder="全部分类"
          popup-class-name="category-cascader-popup"
          style="width: 220px"
        />
      </a-form-item>
      <a-form-item>
        <a-button type="primary" @click="load">查询</a-button>
      </a-form-item>
      <a-form-item>
        <a-button :loading="syncing === 'delta'" :disabled="!selectedGoodIds.length || !!syncing" @click="syncSelected('delta')">同步所选K线差量</a-button>
      </a-form-item>
      <a-form-item>
        <a-button :loading="syncing === 'full'" :disabled="!selectedGoodIds.length || !!syncing" @click="syncSelected('full')">同步所选K线全量</a-button>
      </a-form-item>
    </a-form>
    <div class="add-bar">
      <div class="search-box">
        <ItemNameAutoComplete
          v-model="addKeyword"
          placeholder="搜索饰品中文名或英文名，加入平台监控"
          @select="handleSelectAdd"
        />
      </div>
      <a-button type="primary" :disabled="!selectedAdd" :loading="adding" @click="handleAdd">加入监控</a-button>
    </div>
    <a-table
      :columns="columns"
      :data-source="records"
      :loading="loading"
      row-key="goodId"
      :row-selection="rowSelection"
      :pagination="{ pageSize: 20, showSizeChanger: false }"
      :scroll="{ x: 1200 }"
      :custom-row="customRow"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'item'">
          <div class="item-line">
            <img v-if="record.imageUrl" :src="record.imageUrl" class="thumb" alt="" />
            <div>
              <div>{{ record.name }}</div>
              <div class="en">{{ record.marketHashName || '-' }}</div>
            </div>
          </div>
        </template>
        <template v-else-if="column.key === 'category'">
          {{ record.categoryNames || '-' }}
        </template>
        <template v-else-if="column.key === 'trend'">
          <ItemTrendSpark v-if="(trends[record.goodId] || []).length > 1" :closes="trends[record.goodId]" />
          <span v-else class="trend-empty">-</span>
        </template>
        <template v-else-if="column.key === 'action'">
          <a-button type="link" size="small" @click.stop="openManual(record)">同步</a-button>
          <a-button
            v-if="record.platformWatching === 1"
            type="link"
            size="small"
            danger
            @click.stop="confirmRemove(record)"
          >
            移除
          </a-button>
        </template>
      </template>
    </a-table>
    <a-modal
      v-model:open="manualOpen"
      title="手动同步K线"
      ok-text="写入"
      cancel-text="取消"
      :width="720"
      :confirm-loading="manualSaving"
      @ok="submitManual"
    >
      <div class="manual-item">{{ manualTarget?.name || '-' }}（good_id {{ manualTarget?.goodId }}）</div>
      <div class="manual-tip">选择与数据一致的种类。可直接粘贴，或上传 JSON 文件。data 中每根包含 t、o、c、h、l、v，t 为毫秒时间戳。</div>
      <a-form layout="vertical">
        <a-form-item label="K线种类">
          <a-radio-group v-model:value="manualPeriod" button-style="solid">
            <a-radio-button value="1hour">小时</a-radio-button>
            <a-radio-button value="1day">日</a-radio-button>
            <a-radio-button value="1week">周</a-radio-button>
          </a-radio-group>
        </a-form-item>
        <a-form-item label="JSON">
          <div class="manual-json-bar">
            <a-upload accept=".json,application/json" :show-upload-list="false" :before-upload="fillPayloadFromFile">
              <a-button>上传 JSON</a-button>
            </a-upload>
          </div>
          <a-textarea
            v-model:value="manualPayload"
            :rows="12"
            class="manual-json"
            placeholder='{"code":200,"msg":"Success","data":[{"t":"1761753600000","o":48.8,"c":48.8,"h":48.8,"l":48.8,"v":1}]}'
          />
        </a-form-item>
      </a-form>
    </a-modal>
    <ItemKlineModal ref="klineModalRef" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { message, Modal } from 'ant-design-vue'
import { getCategoryTree } from '@/api/itemCategory'
import { cascaderLeafId, cascaderOptions } from '@/utils/itemCategory'
import { getItemKlineTrends } from '@/api/itemKline'
import ItemKlineModal from '@/components/ItemKlineModal.vue'
import ItemNameAutoComplete from '@/components/ItemNameAutoComplete.vue'
import ItemTrendSpark from '@/components/ItemTrendSpark.vue'
import {
  addPlatformWatch,
  importPlatformKline,
  listPlatformWatch,
  listPlatformWatchUsers,
  removePlatformWatch,
  syncPlatformKlineDelta,
  syncPlatformKlineFull,
  type PlatformWatchItemVO,
  type PlatformWatchUserVO
} from '@/api/platformWatch'
import type { ItemCategoryVO, MarketItemVO } from '@/types'

const loading = ref(false)
const adding = ref(false)
const syncing = ref<'' | 'delta' | 'full'>('')
const records = ref<PlatformWatchItemVO[]>([])
const users = ref<PlatformWatchUserVO[]>([])
const categories = ref<ItemCategoryVO[]>([])
const selectedGoodIds = ref<number[]>([])
const trends = ref<Record<number, number[]>>({})
const addKeyword = ref('')
const selectedAdd = ref<MarketItemVO | null>(null)
const klineModalRef = ref<InstanceType<typeof ItemKlineModal>>()
const manualOpen = ref(false)
const manualSaving = ref(false)
const manualTarget = ref<PlatformWatchItemVO | null>(null)
const manualPeriod = ref<'1hour' | '1day' | '1week'>('1hour')
const manualPayload = ref('')
let listRequestSeq = 0
const filters = reactive<{
  userId?: number
  keyword?: string
}>({})
const categoryPath = ref<number[]>([])

const columns = [
  { title: '饰品', key: 'item', dataIndex: 'name' },
  { title: '磨损', dataIndex: 'wearLevel', width: 120 },
  { title: '分类', key: 'category', width: 180 },
  { title: '价格走势', key: 'trend', width: 140 },
  { title: '关注人数', dataIndex: 'followerCount', width: 100 },
  { title: 'good_id', dataIndex: 'goodId', width: 100 },
  { title: '操作', key: 'action', width: 140 }
]

const userOptions = computed(() => users.value.map(user => ({
  value: user.userId,
  label: user.username || String(user.userId)
})))
const categoryCascaderOptions = computed(() => cascaderOptions(categories.value))
const rowSelection = computed(() => ({
  selectedRowKeys: selectedGoodIds.value,
  onChange: (keys: (string | number)[]) => {
    selectedGoodIds.value = keys.map(key => Number(key))
  }
}))

const loadTrends = async (goodIds: number[], seq: number) => {
  if (!goodIds.length) {
    trends.value = {}
    return
  }
  try {
    const rows = await getItemKlineTrends(goodIds)
    if (seq !== listRequestSeq) return
    const next: Record<number, number[]> = {}
    rows.forEach(row => {
      next[row.goodId] = row.closes || []
    })
    trends.value = next
  } catch {
    if (seq === listRequestSeq) trends.value = {}
  }
}

const customRow = (record: PlatformWatchItemVO) => ({
  onClick: (event: MouseEvent) => {
    const target = event.target as HTMLElement | null
    if (target?.closest('.ant-checkbox-wrapper, .ant-checkbox, .ant-btn')) return
    klineModalRef.value?.show(record.goodId, record.name)
  },
  style: { cursor: 'pointer' }
})

const load = async () => {
  const seq = ++listRequestSeq
  loading.value = true
  try {
    const list = await listPlatformWatch({
      userId: filters.userId,
      keyword: filters.keyword,
      categoryIds: cascaderLeafId(categoryPath.value)?.toString()
    })
    if (seq !== listRequestSeq) return
    records.value = list
    selectedGoodIds.value = []
    loadTrends(list.map(item => item.goodId), seq)
  } finally {
    if (seq === listRequestSeq) loading.value = false
  }
}

const openManual = (record: PlatformWatchItemVO) => {
  manualTarget.value = record
  manualPeriod.value = '1hour'
  manualPayload.value = ''
  manualOpen.value = true
}

const fillPayloadFromFile = (file: File) => {
  if (file.size > 20 * 1024 * 1024) {
    message.warning('JSON 文件不能超过 20MB')
    return false
  }
  const reader = new FileReader()
  reader.onload = () => {
    manualPayload.value = typeof reader.result === 'string' ? reader.result : ''
  }
  reader.onerror = () => message.error('读取文件失败')
  reader.readAsText(file, 'utf-8')
  return false
}

const submitManual = async () => {
  if (!manualTarget.value) {
    throw new Error('未选择饰品')
  }
  const text = manualPayload.value.trim()
  if (!text) {
    message.warning('请粘贴或上传 JSON')
    throw new Error('empty')
  }
  try {
    const parsed = JSON.parse(text) as { data?: unknown }
    if (!parsed || typeof parsed !== 'object' || !Array.isArray(parsed.data)) {
      message.warning('JSON 需包含 data 数组')
      throw new Error('shape')
    }
  } catch (error) {
    if (error instanceof SyntaxError) {
      message.warning('JSON 格式不正确')
    }
    throw error
  }
  manualSaving.value = true
  try {
    const result = await importPlatformKline({
      goodId: manualTarget.value.goodId,
      period: manualPeriod.value,
      payload: text
    })
    message.success(`已写入 ${result.saved} 条`)
    manualOpen.value = false
    if (manualPeriod.value === '1day') {
      loadTrends(records.value.map(item => item.goodId), listRequestSeq)
    }
  } finally {
    manualSaving.value = false
  }
}

const handleSelectAdd = (item: MarketItemVO) => {
  selectedAdd.value = item
  addKeyword.value = item.name
}

const handleAdd = async () => {
  if (!selectedAdd.value) return
  adding.value = true
  try {
    await addPlatformWatch(selectedAdd.value.goodId)
    message.success('已加入平台监控')
    addKeyword.value = ''
    selectedAdd.value = null
    await load()
  } finally {
    adding.value = false
  }
}

const confirmRemove = (record: PlatformWatchItemVO) => {
  Modal.confirm({
    title: '移除平台监控',
    content: `确定取消平台对「${record.name}」的关注吗？已同步的 K 线仍保留。`,
    okText: '移除',
    okType: 'danger',
    cancelText: '取消',
    onOk: async () => {
      await removePlatformWatch(record.goodId)
      message.success('已移除平台监控')
      await load()
    }
  })
}

const syncSelected = async (mode: 'delta' | 'full') => {
  if (!selectedGoodIds.value.length) {
    message.warning('请先选择饰品')
    return
  }
  syncing.value = mode
  try {
    const request = mode === 'delta' ? syncPlatformKlineDelta : syncPlatformKlineFull
    const result = await request(selectedGoodIds.value)
    message.success(`已入队 ${result.queued} 条${mode === 'delta' ? '差量' : '全量'}任务`)
  } finally {
    syncing.value = ''
  }
}

onMounted(async () => {
  const [userList, tree] = await Promise.all([listPlatformWatchUsers(), getCategoryTree()])
  users.value = userList
  categories.value = tree
  await load()
})

watch(addKeyword, (value) => {
  if (selectedAdd.value && selectedAdd.value.name !== value) {
    selectedAdd.value = null
  }
})
</script>

<style scoped>
.filters {
  margin-bottom: 12px;
}

.add-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.search-box {
  width: 360px;
  max-width: 100%;
}

.item-line {
  display: flex;
  align-items: center;
  gap: 8px;
}

.thumb {
  width: 56px;
  height: 40px;
  object-fit: contain;
  background: #f5f5f5;
}

.en {
  color: #8c8c8c;
  font-size: 12px;
}

.trend-empty {
  color: #bfbfbf;
}

.manual-item {
  margin-bottom: 8px;
  font-weight: 600;
}

.manual-tip {
  margin-bottom: 12px;
  color: #8c8c8c;
  font-size: 12px;
  line-height: 1.6;
}

.manual-json-bar {
  margin-bottom: 8px;
}

.manual-json {
  font-family: Consolas, Monaco, monospace;
}
</style>
