<template>
  <div ref="pageRef" class="monitor-page" :class="{ 'is-row-dragging': rowDragActive }">
    <a-spin :spinning="groupLoading">
      <a-result v-if="loadError" status="warning" title="监控分组加载失败" sub-title="请确认已登录，并且两张监控表已经建好">
        <template #extra>
          <a-button type="primary" @click="loadGroups()">重新加载</a-button>
        </template>
      </a-result>
      <a-empty v-else-if="!groups.length" description="还没有监控分组，先建一个分组再添加饰品">
        <a-button type="primary" @click="openCreateGroup">新建分组</a-button>
      </a-empty>
      <template v-else>
        <a-tabs
          v-model:activeKey="activeKey"
          class="monitor-tabs"
          type="editable-card"
          @edit="handleTabEdit"
        >
          <a-tab-pane v-for="group in groups" :key="String(group.id)" :tab="tabTitle(group)" />
          <template #rightExtra>
            <a-button type="link" :disabled="!activeGroup" @click="openEditGroup">编辑分组</a-button>
          </template>
        </a-tabs>
        <div v-if="activeGroup?.remark" class="group-remark">备注：{{ activeGroup.remark }}</div>
        <div class="add-bar">
          <div class="search-box">
            <ItemNameAutoComplete
              v-model="keyword"
              placeholder="搜索饰品中文名或英文名"
              @select="handleSelectItem"
            />
          </div>
          <a-button type="primary" :disabled="!selectedItem" :loading="adding" @click="handleAdd">
            加入监控
          </a-button>
          <a-button :disabled="!activeGroup" @click="openInventory">从库存导入</a-button>
          <a-button :disabled="!activeGroup" :loading="itemLoading" @click="refreshCurrent">刷新</a-button>
        </div>
        <a-table
          :columns="columns"
          :data-source="items"
          :loading="itemLoading"
          row-key="id"
          size="middle"
          :pagination="pagination"
          :scroll="{ x: 1082 }"
          :custom-row="customRow"
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'drag'">
              <span class="drag-handle" title="拖动调整顺序">
                <HolderOutlined />
              </span>
            </template>
            <template v-else-if="column.key === 'item'">
              <div class="item-info">
                <img v-if="record.imageUrl" :src="record.imageUrl" class="item-thumb" alt="" />
                <div v-else class="item-thumb placeholder">无图</div>
                <div class="item-meta">
                  <div class="item-name">{{ record.name }}</div>
                  <div class="item-en">{{ record.marketHashName || '-' }}</div>
                </div>
              </div>
            </template>
            <template v-else-if="column.key === 'wearLevel'">
              <a-tag :color="getWearLevelColor(record.wearLevel)">{{ displayWearLevel(record.wearLevel) }}</a-tag>
            </template>
            <template v-else-if="column.key === 'currentPrice'">
              <span v-if="record.currentPrice != null" class="market-price">¥{{ Number(record.currentPrice).toFixed(2) }}</span>
              <span v-else>-</span>
            </template>
            <template v-else-if="column.key === 'trend'">
              <ItemTrendSpark v-if="(trends[record.goodId] || []).length > 1" :closes="trends[record.goodId]" />
              <span v-else class="trend-empty">-</span>
            </template>
            <template v-else-if="column.key === 'remark'">
              {{ record.remark || '-' }}
            </template>
            <template v-else-if="column.key === 'createTime'">
              {{ formatTime(record.createTime) }}
            </template>
            <template v-else-if="column.key === 'action'">
              <a-button type="link" size="small" @click.stop="openEditItem(record)">备注</a-button>
              <a-button type="link" size="small" danger @click.stop="confirmDeleteItem(record)">移除</a-button>
            </template>
          </template>
        </a-table>
      </template>
    </a-spin>

    <a-modal
      v-model:open="inventoryOpen"
      title="从库存导入"
      :confirm-loading="importing"
      :ok-button-props="{ disabled: selectedGoodIds.length === 0 }"
      ok-text="导入"
      width="760px"
      @ok="submitImport"
    >
      <p class="import-hint">同一饰品持有多件时只导入一次。未绑定目录的库存不能导入。</p>
      <a-input
        v-model:value="inventoryKeyword"
        allow-clear
        placeholder="按饰品名称筛选"
        class="import-search"
      />
      <a-table
        :columns="inventoryColumns"
        :data-source="filteredInventory"
        :loading="inventoryLoading"
        :row-selection="inventoryRowSelection"
        row-key="key"
        size="small"
        :pagination="{ pageSize: 8, showSizeChanger: false }"
        :scroll="{ x: 640 }"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'item'">
            <div class="item-info">
              <img v-if="record.imageUrl" :src="record.imageUrl" class="item-thumb" alt="" />
              <div v-else class="item-thumb placeholder">无图</div>
              <div class="item-meta">
                <div class="item-name">{{ record.name }}</div>
                <div class="item-en">{{ record.marketHashName || '-' }}</div>
              </div>
            </div>
          </template>
          <template v-else-if="column.key === 'wearLevel'">
            <a-tag :color="getWearLevelColor(record.wearLevel)">{{ displayWearLevel(record.wearLevel) }}</a-tag>
          </template>
          <template v-else-if="column.key === 'state'">
            <a-tag v-if="!record.bound" color="warning">未绑定目录</a-tag>
            <a-tag v-else-if="monitoredGoodIds.has(record.goodId)">已在分组</a-tag>
            <span v-else>可导入</span>
          </template>
        </template>
      </a-table>
    </a-modal>

    <a-modal
      v-model:open="groupModalOpen"
      :title="groupModalMode === 'create' ? '新建分组' : '编辑分组'"
      :confirm-loading="groupSaving"
      ok-text="保存"
      @ok="submitGroup"
    >
      <a-form ref="groupFormRef" :model="groupForm" :rules="groupRules" layout="vertical">
        <a-form-item label="分组名称" name="groupName">
          <a-input v-model:value="groupForm.groupName" :maxlength="64" placeholder="例如：步枪、手套" />
        </a-form-item>
        <a-form-item label="备注" name="remark">
          <a-textarea v-model:value="groupForm.remark" :maxlength="500" :rows="3" show-count placeholder="可选" />
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal
      v-model:open="itemModalOpen"
      title="编辑备注"
      :confirm-loading="itemSaving"
      ok-text="保存"
      @ok="submitItemRemark"
    >
      <div class="edit-item-name">{{ editingItem?.name }}</div>
      <a-textarea v-model:value="itemRemark" :maxlength="500" :rows="3" show-count placeholder="给这件饰品写一句备注" />
    </a-modal>
    <ItemKlineModal ref="klineModalRef" />
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { message, Modal } from 'ant-design-vue'
import type { FormInstance } from 'ant-design-vue'
import { HolderOutlined } from '@ant-design/icons-vue'
import dayjs from 'dayjs'
import ItemNameAutoComplete from '@/components/ItemNameAutoComplete.vue'
import ItemTrendSpark from '@/components/ItemTrendSpark.vue'
import ItemKlineModal from '@/components/ItemKlineModal.vue'
import { getItemKlineTrends } from '@/api/itemKline'
import {
  createMonitorGroup,
  createMonitorItem,
  deleteMonitorGroup,
  deleteMonitorItem,
  importMonitorItems,
  listMonitorGroups,
  listMonitorItems,
  sortMonitorItems,
  updateMonitorGroup,
  updateMonitorItem,
  type ItemMonitorGroupVO,
  type ItemMonitorVO
} from '@/api/itemMonitor'
import { getInventoryItems } from '@/api/item'
import type { ItemVO, MarketItemVO } from '@/types'
import { displayWearLevel, getWearLevelColor } from '@/utils/wearLevel'

/** 分组用标签页切换。当前标签记在 sessionStorage，刷新页面后仍停在这一组。排序值不展示。饰品和价格走势点击打开 K 线，其余列按住拖动调整顺序。 */
const GROUP_TAB_KEY = 'item-monitor-active-group'
const groups = ref<ItemMonitorGroupVO[]>([])
const items = ref<ItemMonitorVO[]>([])
const activeKey = ref(sessionStorage.getItem(GROUP_TAB_KEY) || '')
const pageCurrent = ref(1)
const groupLoading = ref(false)
const loadError = ref(false)
const itemLoading = ref(false)
const adding = ref(false)
const keyword = ref('')
const selectedItem = ref<MarketItemVO | null>(null)
const groupModalOpen = ref(false)
const groupModalMode = ref<'create' | 'edit'>('create')
const groupSaving = ref(false)
const groupFormRef = ref<FormInstance>()
const groupForm = reactive({ groupName: '', remark: '' })
const itemModalOpen = ref(false)
const itemSaving = ref(false)
const itemRemark = ref('')
const editingItem = ref<ItemMonitorVO | null>(null)
const klineModalRef = ref<InstanceType<typeof ItemKlineModal>>()
const trends = ref<Record<number, number[]>>({})
const inventoryOpen = ref(false)
const inventoryLoading = ref(false)
const importing = ref(false)
const inventoryKeyword = ref('')
const inventoryRows = ref<InventoryPick[]>([])
const selectedKeys = ref<string[]>([])
const pageRef = ref<HTMLElement>()
const draggingId = ref<number | null>(null)
const rowDragActive = ref(false)
let itemRequestSeq = 0
let dragStartY = 0
let rowShifting = false
let dragChanged = false
let orderBeforeDrag: ItemMonitorVO[] | null = null
let dragGroupId: number | null = null
const OPEN_COLUMNS = new Set(['item', 'trend'])

interface InventoryPick {
  key: string
  goodId?: number
  name: string
  marketHashName?: string
  imageUrl?: string
  wearLevel?: string
  count: number
  bound: boolean
}

const groupRules = {
  groupName: [
    { required: true, message: '请输入分组名称', trigger: 'blur' },
    { max: 64, message: '分组名称不超过 64 字', trigger: 'blur' }
  ],
  remark: [{ max: 500, message: '备注不超过 500 字', trigger: 'blur' }]
}

const columnDefs: { title: string; key: string; dataIndex?: string; width?: number; ellipsis?: boolean }[] = [
  { title: '', key: 'drag', width: 42 },
  { title: '饰品', key: 'item', dataIndex: 'name' },
  { title: '磨损', key: 'wearLevel', dataIndex: 'wearLevel', width: 120 },
  { title: '市场价', key: 'currentPrice', dataIndex: 'currentPrice', width: 120 },
  { title: '价格走势', key: 'trend', width: 140 },
  { title: '备注', key: 'remark', dataIndex: 'remark', ellipsis: true },
  { title: '加入时间', key: 'createTime', dataIndex: 'createTime', width: 170 },
  { title: '操作', key: 'action', width: 140 }
]

const columns = computed(() => columnDefs.map(column => ({
  ...column,
  customCell: (record: ItemMonitorVO) => ({
    class: [
      'monitor-col',
      `monitor-key-${column.key}`,
      OPEN_COLUMNS.has(column.key) ? 'is-open-col' : 'is-drag-col'
    ].join(' '),
    onPointerdown: (event: PointerEvent) => startRowDrag(record, column.key, event)
  })
})))

const pagination = computed(() => ({
  current: pageCurrent.value,
  pageSize: 20,
  showSizeChanger: false,
  showTotal: (total: number) => `共 ${total} 件`,
  onChange: (page: number) => {
    pageCurrent.value = page
  }
}))

const inventoryColumns = [
  { title: '饰品', key: 'item', dataIndex: 'name' },
  { title: '磨损', key: 'wearLevel', dataIndex: 'wearLevel', width: 110 },
  { title: '持有', dataIndex: 'count', width: 72 },
  { title: '状态', key: 'state', width: 110 }
]

const activeGroup = computed(() => groups.value.find(group => String(group.id) === activeKey.value))
const monitoredGoodIds = computed(() => new Set(items.value.map(item => item.goodId)))
const filteredInventory = computed(() => {
  const keywordText = inventoryKeyword.value.trim().toLowerCase()
  if (!keywordText) return inventoryRows.value
  return inventoryRows.value.filter(row =>
    row.name.toLowerCase().includes(keywordText)
    || (row.marketHashName || '').toLowerCase().includes(keywordText)
  )
})
const selectedGoodIds = computed(() => inventoryRows.value
  .filter(row => selectedKeys.value.includes(row.key) && row.goodId != null && row.bound)
  .map(row => row.goodId as number))
const inventoryRowSelection = computed(() => ({
  selectedRowKeys: selectedKeys.value,
  onChange: (keys: (string | number)[]) => {
    selectedKeys.value = keys.map(key => String(key))
  },
  getCheckboxProps: (record: InventoryPick) => ({
    disabled: !record.bound || (record.goodId != null && monitoredGoodIds.value.has(record.goodId))
  })
}))

const tabTitle = (group: ItemMonitorGroupVO) => `${group.groupName}（${group.itemCount ?? 0}）`

const formatTime = (value?: string) => (value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '-')

const loadItems = async () => {
  const groupId = Number(activeKey.value)
  if (!groupId) {
    items.value = []
    return
  }
  const seq = ++itemRequestSeq
  itemLoading.value = true
  try {
    const list = await listMonitorItems(groupId)
    if (seq !== itemRequestSeq) return
    items.value = list
    loadTrends(list.map(item => item.goodId), seq)
  } finally {
    if (seq === itemRequestSeq) itemLoading.value = false
  }
}

const loadTrends = async (goodIds: number[], seq: number) => {
  if (!goodIds.length) {
    trends.value = {}
    return
  }
  try {
    const rows = await getItemKlineTrends(goodIds)
    if (seq !== itemRequestSeq) return
    const next: Record<number, number[]> = {}
    rows.forEach(row => {
      next[row.goodId] = row.closes || []
    })
    trends.value = next
  } catch {
    if (seq === itemRequestSeq) trends.value = {}
  }
}

const columnKeyOf = (el: Element | null) => {
  if (!el) return ''
  const found = [...el.classList].find(name => name.startsWith('monitor-key-'))
  return found ? found.slice('monitor-key-'.length) : ''
}

const cellTop = (el: HTMLElement) => {
  const rect = el.getBoundingClientRect()
  const transform = getComputedStyle(el).transform
  if (!transform || transform === 'none') return rect.top
  return rect.top - new DOMMatrix(transform).m42
}

const bodyRows = () => {
  const rows: HTMLElement[] = []
  pageRef.value?.querySelectorAll<HTMLElement>('tbody tr[data-row-key]').forEach(row => {
    rows.push(row)
  })
  return rows
}

const rowTop = (row: HTMLElement) => {
  const cell = row.querySelector('td')
  return cell ? cellTop(cell) : cellTop(row)
}

const captureRowTops = () => {
  const map = new Map<string, number>()
  bodyRows().forEach(row => {
    const key = row.dataset.rowKey
    if (key) map.set(key, rowTop(row))
  })
  return map
}

const playRowShift = (before: Map<string, number>) => {
  bodyRows().forEach(row => {
    const key = row.dataset.rowKey
    if (!key || !before.has(key)) return
    const dy = before.get(key)! - rowTop(row)
    if (Math.abs(dy) < 1) return
    row.querySelectorAll<HTMLElement>('td').forEach(cell => {
      cell.getAnimations().forEach(animation => animation.cancel())
      cell.animate(
        [
          { transform: `translate3d(0, ${dy}px, 0)` },
          { transform: 'translate3d(0, 0, 0)' }
        ],
        { duration: 220, easing: 'cubic-bezier(0.22, 1, 0.36, 1)' }
      )
    })
  })
}

const shiftRowToward = (pointerY: number) => {
  if (rowShifting || draggingId.value == null) return
  const rows = bodyRows()
  const fromIndex = rows.findIndex(row => row.dataset.rowKey === String(draggingId.value))
  if (fromIndex < 0) return
  const current = rows[fromIndex]
  const currentMid = rowTop(current) + current.offsetHeight / 2
  let target: HTMLElement | null = null
  if (pointerY > currentMid && fromIndex < rows.length - 1) {
    const next = rows[fromIndex + 1]
    if (pointerY > rowTop(next) + next.offsetHeight / 2) target = next
  } else if (pointerY < currentMid && fromIndex > 0) {
    const prev = rows[fromIndex - 1]
    if (pointerY < rowTop(prev) + prev.offsetHeight / 2) target = prev
  }
  const targetId = target?.dataset.rowKey ? Number(target.dataset.rowKey) : NaN
  if (!targetId || targetId === draggingId.value) return
  const next = items.value.slice()
  const from = next.findIndex(item => item.id === draggingId.value)
  const to = next.findIndex(item => item.id === targetId)
  if (from < 0 || to < 0 || Math.abs(from - to) !== 1) return
  const before = captureRowTops()
  const [picked] = next.splice(from, 1)
  next.splice(to, 0, picked)
  rowShifting = true
  dragChanged = true
  items.value = next
  nextTick(() => {
    playRowShift(before)
    rowShifting = false
  })
}

const onRowPointerMove = (event: PointerEvent) => {
  if (draggingId.value == null) return
  if (!rowDragActive.value) {
    if (Math.abs(event.clientY - dragStartY) < 4) return
    rowDragActive.value = true
  }
  shiftRowToward(event.clientY)
}

const unbindRowDrag = () => {
  window.removeEventListener('pointermove', onRowPointerMove)
  window.removeEventListener('pointerup', endRowDrag)
  window.removeEventListener('pointercancel', endRowDrag)
  window.removeEventListener('blur', endRowDrag)
}

const endRowDrag = async () => {
  if (draggingId.value == null && !dragChanged) {
    unbindRowDrag()
    return
  }
  const changed = dragChanged
  const previous = orderBeforeDrag
  const groupId = dragGroupId
  draggingId.value = null
  rowDragActive.value = false
  dragChanged = false
  orderBeforeDrag = null
  dragGroupId = null
  unbindRowDrag()
  if (!changed || !previous || groupId == null) return
  try {
    await sortMonitorItems({
      groupId,
      ids: items.value.map(item => item.id)
    })
  } catch {
    items.value = previous
  }
}

const startRowDrag = (record: ItemMonitorVO, key: string, event: PointerEvent) => {
  if (event.button !== 0 || OPEN_COLUMNS.has(key)) return
  const target = event.target as HTMLElement | null
  if (target?.closest('.ant-btn')) return
  unbindRowDrag()
  dragStartY = event.clientY
  dragChanged = false
  rowDragActive.value = false
  orderBeforeDrag = items.value.slice()
  dragGroupId = activeGroup.value?.id ?? null
  draggingId.value = record.id
  window.addEventListener('pointermove', onRowPointerMove)
  window.addEventListener('pointerup', endRowDrag)
  window.addEventListener('pointercancel', endRowDrag)
  window.addEventListener('blur', endRowDrag)
  event.preventDefault()
}

const customRow = (record: ItemMonitorVO) => ({
  class: draggingId.value === record.id ? 'is-row-source' : '',
  onClick: (event: MouseEvent) => {
    const target = event.target as HTMLElement | null
    if (!target || target.closest('.ant-btn')) return
    const key = columnKeyOf(target.closest('td'))
    if (!OPEN_COLUMNS.has(key)) return
    klineModalRef.value?.show(record.goodId, record.name)
  }
})

const loadGroups = async (preferKey?: string, silent = false) => {
  if (!silent) groupLoading.value = true
  loadError.value = false
  try {
    const list = await listMonitorGroups()
    groups.value = list
    const keys = list.map(group => String(group.id))
    const remembered = preferKey || activeKey.value || sessionStorage.getItem(GROUP_TAB_KEY) || ''
    const next = remembered && keys.includes(remembered) ? remembered : (keys[0] || '')
    if (next === activeKey.value) {
      if (next) await loadItems()
      else items.value = []
    } else {
      activeKey.value = next
    }
  } catch {
    if (!silent) {
      loadError.value = true
      groups.value = []
      items.value = []
    }
  } finally {
    if (!silent) groupLoading.value = false
  }
}

const refreshCurrent = () => {
  loadGroups(activeKey.value, true)
}

watch(activeKey, (key, prev) => {
  if (draggingId.value != null) {
    dragChanged = false
    void endRowDrag()
  }
  if (key) sessionStorage.setItem(GROUP_TAB_KEY, key)
  if (key !== prev) pageCurrent.value = 1
  if (key === prev) return
  loadItems()
})

watch(keyword, (value) => {
  if (selectedItem.value && selectedItem.value.name !== value) {
    selectedItem.value = null
  }
})

const openCreateGroup = () => {
  groupModalMode.value = 'create'
  groupForm.groupName = ''
  groupForm.remark = ''
  groupModalOpen.value = true
}

const openEditGroup = () => {
  if (!activeGroup.value) return
  groupModalMode.value = 'edit'
  groupForm.groupName = activeGroup.value.groupName
  groupForm.remark = activeGroup.value.remark || ''
  groupModalOpen.value = true
}

const submitGroup = async () => {
  await groupFormRef.value?.validate()
  groupSaving.value = true
  try {
    const payload = {
      groupName: groupForm.groupName.trim(),
      remark: groupForm.remark.trim() || undefined
    }
    if (groupModalMode.value === 'create') {
      const created = await createMonitorGroup(payload)
      message.success('分组已创建')
      groupModalOpen.value = false
      await loadGroups(String(created.id))
      return
    }
    if (!activeGroup.value) return
    await updateMonitorGroup({ id: activeGroup.value.id, ...payload })
    message.success('分组已保存')
    groupModalOpen.value = false
    await loadGroups(String(activeGroup.value.id))
  } finally {
    groupSaving.value = false
  }
}

const confirmDeleteGroup = (group: ItemMonitorGroupVO) => {
  Modal.confirm({
    title: '删除分组',
    content: `确定删除分组「${group.groupName}」吗？分组里的监控饰品会一起删除，已同步的 K 线仍保留。`,
    okText: '删除',
    okType: 'danger',
    cancelText: '取消',
    onOk: async () => {
      await deleteMonitorGroup(group.id)
      message.success('分组已删除')
      await loadGroups()
    }
  })
}

const handleTabEdit = (targetKey: string | MouseEvent, action: 'add' | 'remove') => {
  if (action === 'add') {
    openCreateGroup()
    return
  }
  const group = groups.value.find(item => String(item.id) === String(targetKey))
  if (group) confirmDeleteGroup(group)
}

const handleSelectItem = (item: MarketItemVO) => {
  selectedItem.value = item
  keyword.value = item.name
}

const handleAdd = async () => {
  if (!activeGroup.value || !selectedItem.value) return
  adding.value = true
  try {
    await createMonitorItem({
      groupId: activeGroup.value.id,
      goodId: selectedItem.value.goodId
    })
    message.success('已加入监控')
    activeGroup.value.itemCount = (activeGroup.value.itemCount ?? 0) + 1
    keyword.value = ''
    selectedItem.value = null
    await loadItems()
  } finally {
    adding.value = false
  }
}

const groupInventory = (list: ItemVO[]) => {
  const grouped = new Map<string, InventoryPick>()
  list.forEach(item => {
    const bound = item.goodId != null
    const key = bound ? `g-${item.goodId}` : `u-${item.id}`
    const current = grouped.get(key)
    if (current) {
      current.count += 1
      return
    }
    grouped.set(key, {
      key,
      goodId: item.goodId,
      name: item.itemName,
      marketHashName: item.marketHashName,
      imageUrl: item.imageUrl,
      wearLevel: item.wearLevel,
      count: 1,
      bound
    })
  })
  return [...grouped.values()]
}

const openInventory = async () => {
  inventoryOpen.value = true
  inventoryKeyword.value = ''
  selectedKeys.value = []
  inventoryLoading.value = true
  try {
    inventoryRows.value = groupInventory(await getInventoryItems())
  } catch {
    inventoryRows.value = []
  } finally {
    inventoryLoading.value = false
  }
}

const submitImport = async () => {
  if (!activeGroup.value || selectedGoodIds.value.length === 0) return
  importing.value = true
  try {
    const result = await importMonitorItems({
      groupId: activeGroup.value.id,
      goodIds: selectedGoodIds.value
    })
    if (result.addedCount > 0) {
      message.success(result.skippedCount > 0
        ? `已导入 ${result.addedCount} 件，跳过 ${result.skippedCount} 件已在分组中的饰品`
        : `已导入 ${result.addedCount} 件`)
      activeGroup.value.itemCount = (activeGroup.value.itemCount ?? 0) + result.addedCount
    } else {
      message.info('所选饰品已在当前分组')
    }
    inventoryOpen.value = false
    selectedKeys.value = []
    await loadItems()
  } finally {
    importing.value = false
  }
}

const openEditItem = (record: ItemMonitorVO) => {
  editingItem.value = record
  itemRemark.value = record.remark || ''
  itemModalOpen.value = true
}

const submitItemRemark = async () => {
  if (!editingItem.value) return
  itemSaving.value = true
  try {
    await updateMonitorItem({
      id: editingItem.value.id,
      remark: itemRemark.value.trim()
    })
    message.success('备注已保存')
    itemModalOpen.value = false
    await loadItems()
  } finally {
    itemSaving.value = false
  }
}

const confirmDeleteItem = (record: ItemMonitorVO) => {
  Modal.confirm({
    title: '移除饰品',
    content: `确定将「${record.name}」移出当前分组吗？已同步的 K 线仍保留。`,
    okText: '移除',
    okType: 'danger',
    cancelText: '取消',
    onOk: async () => {
      await deleteMonitorItem(record.id)
      message.success('已移除')
      const group = groups.value.find(item => String(item.id) === activeKey.value)
      if (group && (group.itemCount ?? 0) > 0) {
        group.itemCount = (group.itemCount ?? 0) - 1
      }
      await loadItems()
    }
  })
}

onBeforeUnmount(() => {
  dragChanged = false
  void endRowDrag()
})

onMounted(() => {
  loadGroups()
})
</script>

<style scoped>
.monitor-page {
  min-height: 280px;
}

.monitor-tabs :deep(.ant-tabs-content-holder) {
  display: none;
}

.monitor-page.is-row-dragging {
  user-select: none;
  cursor: grabbing;
}

.monitor-page.is-row-dragging :deep(.ant-table-wrapper) {
  cursor: grabbing;
}

.drag-handle {
  display: inline-flex;
  color: #bfbfbf;
  cursor: grab;
  transition: color 0.2s ease, transform 0.2s ease;
}

.monitor-page :deep(td.is-drag-col) {
  cursor: grab;
}

.monitor-page :deep(td.is-drag-col:hover) .drag-handle {
  color: #1677ff;
  transform: scale(1.12);
}

.monitor-page :deep(td.is-drag-col .ant-btn) {
  cursor: pointer;
}

.monitor-page :deep(td.is-open-col) {
  cursor: pointer;
}

.monitor-page :deep(tr.is-row-source > td) {
  background: #e6f4ff !important;
}

.group-remark {
  margin: -4px 0 12px;
  color: #8c8c8c;
  font-size: 13px;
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

.item-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.item-thumb {
  width: 64px;
  height: 48px;
  object-fit: contain;
  border-radius: 6px;
  background: #f5f5f5;
  flex-shrink: 0;
}

.item-thumb.placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #bfbfbf;
}

.item-meta {
  min-width: 0;
}

.item-name {
  font-weight: 600;
  line-height: 1.4;
}

.item-en {
  color: #8c8c8c;
  font-size: 12px;
  line-height: 1.4;
  word-break: break-all;
}

.market-price {
  color: #d46b08;
  font-weight: 600;
}

.trend-empty {
  color: #bfbfbf;
}

.edit-item-name {
  margin-bottom: 8px;
  font-weight: 600;
}

.import-hint {
  margin-bottom: 12px;
  color: #8c8c8c;
}

.import-search {
  margin-bottom: 12px;
}

@media (max-width: 768px) {
  .add-bar {
    flex-direction: column;
    align-items: stretch;
  }

  .search-box {
    width: 100%;
  }
}
</style>
