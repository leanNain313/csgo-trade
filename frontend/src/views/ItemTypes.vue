<template>
  <div class="category-page">
    <div class="filter-bar">
      <a-input
        v-model:value="keyword"
        allow-clear
        placeholder="搜索分类"
        class="filter-search"
        @press-enter="search"
      />
      <a-button type="primary" @click="search">查询</a-button>
      <a-button @click="openCreate()">新增分类</a-button>
    </div>

    <a-spin :spinning="loading">
      <div class="category-body">
        <aside class="category-panel">
          <div class="category-title">分类</div>
          <div
            class="category-item"
            :class="{ active: selectedId == null }"
            @click="selectAll"
          >
            <span>全部</span>
            <span class="category-count">{{ totalCount }}</span>
          </div>
          <div
            v-for="cat in sideCategories"
            :key="cat.id"
            class="category-item"
            :class="{ active: activeRootId === cat.id }"
            @click="selectNode(cat.id)"
          >
            <span class="category-name">{{ cat.categoryName }}</span>
            <span class="category-count">{{ cat.itemCount || 0 }}</span>
          </div>
        </aside>

        <div class="list-area">
          <div class="list-head">
            <div class="crumb">
              <span class="crumb-link" :class="{ current: selectedId == null }" @click="selectAll">全部</span>
              <template v-for="node in breadcrumb" :key="node.id">
                <span class="crumb-sep">/</span>
                <span
                  class="crumb-link"
                  :class="{ current: node.id === selectedId }"
                  @click="selectNode(node.id)"
                >{{ node.categoryName }}</span>
              </template>
            </div>
            <a-space v-if="selectedNode">
              <a-button size="small" @click="openCreate(selectedNode.id)">新增下级</a-button>
              <a-button size="small" @click="openEdit(selectedNode)">编辑</a-button>
              <a-button size="small" @click="openLink(selectedNode)">关联饰品</a-button>
              <a-button size="small" @click="openMerge(selectedNode)">合并</a-button>
              <a-button size="small" danger @click="handleDelete(selectedNode)">删除</a-button>
            </a-space>
          </div>
          <div v-if="selectedNode" class="current-meta">
            {{ levelLabel(selectedNode.level) }} · 排序 {{ selectedNode.sortOrder || 0 }} · 已关联 {{ selectedNode.itemCount || 0 }}
          </div>
          <div v-if="rightList.length" class="manage-list">
            <div v-for="node in rightList" :key="node.id" class="manage-item" @click="selectNode(node.id)">
              <div class="manage-main">
                <span class="manage-name">{{ node.categoryName }}</span>
                <span v-if="appliedKeyword && node.parentName" class="parent-hint">{{ node.parentName }}</span>
              </div>
              <span class="category-count">{{ node.itemCount || 0 }}</span>
              <span class="manage-actions" @click.stop>
                <a-button type="link" size="small" @click="openEdit(node)">编辑</a-button>
                <a-button type="link" size="small" @click="openLink(node)">关联饰品</a-button>
                <a-button type="link" size="small" @click="openMerge(node)">合并</a-button>
                <a-button type="link" size="small" danger @click="handleDelete(node)">删除</a-button>
              </span>
            </div>
          </div>
          <a-empty v-else :description="appliedKeyword ? '没有匹配的分类' : '没有下级分类'" />
        </div>
      </div>
    </a-spin>

    <a-modal
      v-model:open="editOpen"
      :title="form.id ? '编辑分类' : '新增分类'"
      :confirm-loading="saving"
      ok-text="保存"
      cancel-text="取消"
      @ok="submitEdit"
    >
      <a-form layout="vertical">
        <a-form-item label="分类名称" required>
          <a-input v-model:value="form.categoryName" placeholder="请输入分类名称" />
        </a-form-item>
        <a-form-item label="上级分类">
          <a-select
            v-model:value="form.parentId"
            allow-clear
            show-search
            option-filter-prop="label"
            placeholder="无，作为一级分类"
            :options="parentOptions"
          />
        </a-form-item>
        <a-form-item label="排序">
          <a-input-number v-model:value="form.sortOrder" :min="0" style="width: 100%" />
        </a-form-item>
      </a-form>
    </a-modal>
    <a-modal
      v-model:open="linkOpen"
      :title="`关联饰品 - ${linkCategoryName}`"
      :footer="null"
      :width="860"
      destroy-on-close
      @cancel="loadData"
    >
      <a-form layout="inline" style="margin-bottom: 12px">
        <a-form-item label="名称">
          <a-input v-model:value="linkKeyword" allow-clear placeholder="中文名或英文名" @press-enter="searchLinks" />
        </a-form-item>
        <a-form-item>
          <a-checkbox v-model:checked="linkedOnly" @change="searchLinks">只看已关联</a-checkbox>
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="searchLinks">查询</a-button>
        </a-form-item>
      </a-form>
      <a-table
        :columns="linkColumns"
        :data-source="linkRecords"
        :loading="linkLoading"
        :pagination="linkPagination"
        :row-selection="rowSelection"
        row-key="id"
        size="small"
        @change="onLinkTableChange"
      />
    </a-modal>
    <a-modal
      v-model:open="mergeOpen"
      title="合并分类"
      :confirm-loading="mergeSaving"
      ok-text="合并并删除对方"
      cancel-text="取消"
      @ok="submitMerge"
    >
      <p class="merge-hint">
        保留「{{ mergeKeeper?.categoryName }}」。对方分类里还没挂到这里的饰品会补上，已经有的不重复。合并后删除对方分类，它的下级改挂到当前分类下。
      </p>
      <a-select
        v-model:value="mergeAbsorbedId"
        show-search
        option-filter-prop="label"
        placeholder="选择要并入的分类"
        style="width: 100%"
        :options="mergeOptions"
      />
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { Modal, message } from 'ant-design-vue'
import {
  deleteCategory,
  getCategoryItems,
  mergeCategory,
  getCategoryPage,
  saveCategory,
  setCategoryItemLinked,
  updateCategory,
  type CategoryMarketItem,
  type ItemCategoryVO
} from '@/api/itemCategory'
import { parentCategoryOptions } from '@/utils/itemCategory'

const keyword = ref('')
const appliedKeyword = ref('')
const loading = ref(false)
const roots = ref<ItemCategoryVO[]>([])
const nodeMap = ref(new Map<number, ItemCategoryVO>())
const selectedId = ref<number | null>(null)
const editOpen = ref(false)
const saving = ref(false)
const form = reactive<{ id?: number; categoryName: string; parentId?: number; sortOrder: number }>({
  categoryName: '',
  sortOrder: 0
})
const linkOpen = ref(false)
const mergeOpen = ref(false)
const mergeSaving = ref(false)
const mergeKeeper = ref<ItemCategoryVO>()
const mergeAbsorbedId = ref<number>()
const linkCategoryId = ref<number>()
const linkCategoryName = ref('')
const linkKeyword = ref('')
const linkedOnly = ref(false)
const linkLoading = ref(false)
const linkRecords = ref<CategoryMarketItem[]>([])
const linkPagination = reactive({ current: 1, pageSize: 10, total: 0, showSizeChanger: true })
const linkColumns = [
  { title: '饰品名称', dataIndex: 'name', ellipsis: true },
  { title: '英文名', dataIndex: 'marketHashName', ellipsis: true },
  { title: '磨损', dataIndex: 'wearLevel', width: 110 }
]

const parentOptions = computed(() => parentCategoryOptions(roots.value, form.id))
const mergeOptions = computed(() => {
  const keeperId = mergeKeeper.value?.id
  const options: { value: number; label: string }[] = []
  for (const node of nodeMap.value.values()) {
    if (node.id === keeperId) continue
    options.push({ value: node.id, label: categoryPathLabel(node) })
  }
  options.sort((a, b) => a.label.localeCompare(b.label, 'zh'))
  return options
})
const totalCount = computed(() => nodeMap.value.size)
const selectedNode = computed(() => selectedId.value == null ? undefined : nodeMap.value.get(selectedId.value))
const breadcrumb = computed(() => {
  const list: ItemCategoryVO[] = []
  let current = selectedNode.value
  const guard = new Set<number>()
  while (current && !guard.has(current.id)) {
    guard.add(current.id)
    list.unshift(current)
    current = current.parentId != null ? nodeMap.value.get(current.parentId) : undefined
  }
  return list
})
const activeRootId = computed(() => breadcrumb.value[0]?.id)
const sideCategories = computed(() => {
  const text = appliedKeyword.value.trim()
  if (!text) return roots.value
  return roots.value.filter(node => subtreeHasName(node, text))
})
const rightList = computed(() => {
  const text = appliedKeyword.value.trim()
  const scope = selectedNode.value ? selectedNode.value.children || [] : roots.value
  if (!text) return scope
  const matched: ItemCategoryVO[] = []
  collectMatches(selectedNode.value ? [selectedNode.value] : roots.value, text, matched)
  return matched.filter(node => !selectedNode.value || node.id !== selectedNode.value.id)
})
const rowSelection = computed(() => ({
  selectedRowKeys: linkRecords.value.filter(item => item.linked === 1).map(item => item.id),
  onSelect: (record: CategoryMarketItem, selected: boolean) => toggleLink(record, selected),
  onSelectAll: async (selected: boolean, _rows: CategoryMarketItem[], changeRows: CategoryMarketItem[]) => {
    for (const row of changeRows) {
      await toggleLink(row, selected)
    }
  }
}))

const categoryPathLabel = (node: ItemCategoryVO) => {
  const names: string[] = []
  let current: ItemCategoryVO | undefined = node
  const guard = new Set<number>()
  while (current && !guard.has(current.id)) {
    guard.add(current.id)
    names.unshift(current.categoryName)
    current = current.parentId != null ? nodeMap.value.get(current.parentId) : undefined
  }
  return names.join(' / ')
}

const levelLabel = (level?: number) => {
  if (level === 1) return '一级'
  if (level === 2) return '二级'
  return level ? `${level}级` : '-'
}

const subtreeHasName = (node: ItemCategoryVO, text: string): boolean => {
  if (node.categoryName.includes(text)) return true
  return (node.children || []).some(child => subtreeHasName(child, text))
}

const collectMatches = (nodes: ItemCategoryVO[], text: string, out: ItemCategoryVO[]) => {
  for (const node of nodes) {
    if (node.categoryName.includes(text)) out.push(node)
    if (node.children?.length) collectMatches(node.children, text, out)
  }
}

const buildCategoryTree = (flat: ItemCategoryVO[]) => {
  const nodes = new Map<number, ItemCategoryVO>()
  for (const item of flat) {
    nodes.set(item.id, { ...item, children: [] })
  }
  const nextRoots: ItemCategoryVO[] = []
  for (const node of nodes.values()) {
    const parent = node.parentId != null ? nodes.get(node.parentId) : undefined
    if (parent) parent.children!.push(node)
    else nextRoots.push(node)
  }
  const sortList = (list: ItemCategoryVO[]) => {
    list.sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0) || a.id - b.id)
    for (const node of list) {
      if (node.children?.length) sortList(node.children)
    }
  }
  sortList(nextRoots)
  return { nextRoots, nodes }
}

const loadData = async () => {
  loading.value = true
  try {
    const size = 500
    let current = 1
    let total = 0
    const flat: ItemCategoryVO[] = []
    do {
      const page = await getCategoryPage({ current, size })
      total = page.total
      flat.push(...(page.records || []))
      current += 1
      if (!page.records?.length) break
    } while (flat.length < total)
    const built = buildCategoryTree(flat)
    roots.value = built.nextRoots
    nodeMap.value = built.nodes
    if (selectedId.value != null && !built.nodes.has(selectedId.value)) {
      selectedId.value = null
    }
  } finally {
    loading.value = false
  }
}

const search = () => {
  appliedKeyword.value = keyword.value.trim()
}

const selectAll = () => {
  selectedId.value = null
  appliedKeyword.value = ''
  keyword.value = ''
}

const selectNode = (id: number) => {
  selectedId.value = id
  appliedKeyword.value = ''
  keyword.value = ''
}

const openCreate = (parentId?: number) => {
  form.id = undefined
  form.categoryName = ''
  form.parentId = parentId
  form.sortOrder = 0
  editOpen.value = true
}

const openEdit = (record: ItemCategoryVO) => {
  form.id = record.id
  form.categoryName = record.categoryName
  form.parentId = record.parentId ?? undefined
  form.sortOrder = record.sortOrder || 0
  editOpen.value = true
}

const submitEdit = async () => {
  const categoryName = form.categoryName.trim()
  if (!categoryName) {
    message.warning('请输入分类名称')
    return
  }
  saving.value = true
  try {
    const payload: Partial<ItemCategoryVO> = {
      id: form.id,
      categoryName,
      parentId: form.parentId ?? null,
      sortOrder: form.sortOrder ?? 0
    }
    if (form.id) {
      await updateCategory(payload)
    } else {
      await saveCategory(payload)
    }
    message.success('已保存')
    editOpen.value = false
    await loadData()
  } finally {
    saving.value = false
  }
}

const openMerge = (record: ItemCategoryVO) => {
  mergeKeeper.value = record
  mergeAbsorbedId.value = undefined
  mergeOpen.value = true
}

const submitMerge = async () => {
  const keeper = mergeKeeper.value
  if (!keeper || mergeAbsorbedId.value == null) {
    message.warning('请选择要并入的分类')
    return Promise.reject()
  }
  mergeSaving.value = true
  try {
    await mergeCategory(keeper.id, mergeAbsorbedId.value)
    message.success(`已合并，保留「${keeper.categoryName}」`)
    if (selectedId.value === mergeAbsorbedId.value) {
      selectedId.value = keeper.id
    }
    mergeOpen.value = false
    await loadData()
  } finally {
    mergeSaving.value = false
  }
}

const handleDelete = (record: ItemCategoryVO) => {
  Modal.confirm({
    title: '删除分类',
    content: `确定删除「${record.categoryName}」吗？有下级或已关联饰品时无法删除。`,
    okText: '删除',
    okType: 'danger',
    cancelText: '取消',
    onOk: async () => {
      await deleteCategory(record.id)
      message.success('已删除')
      if (selectedId.value === record.id) {
        selectedId.value = record.parentId ?? null
      }
      await loadData()
    }
  })
}

const loadLinks = async () => {
  if (!linkCategoryId.value) return
  linkLoading.value = true
  try {
    const page = await getCategoryItems(linkCategoryId.value, {
      current: linkPagination.current,
      size: linkPagination.pageSize,
      keyword: linkKeyword.value || undefined,
      linkedOnly: linkedOnly.value || undefined
    })
    linkRecords.value = page.records
    linkPagination.total = page.total
  } finally {
    linkLoading.value = false
  }
}

const openLink = (record: ItemCategoryVO) => {
  linkCategoryId.value = record.id
  linkCategoryName.value = record.categoryName
  linkKeyword.value = ''
  linkedOnly.value = false
  linkPagination.current = 1
  linkOpen.value = true
  loadLinks()
}

const searchLinks = () => {
  linkPagination.current = 1
  loadLinks()
}

const onLinkTableChange = (page: { current: number; pageSize: number }) => {
  linkPagination.current = page.current
  linkPagination.pageSize = page.pageSize
  loadLinks()
}

const toggleLink = async (record: CategoryMarketItem, selected: boolean) => {
  if (!linkCategoryId.value) return
  const next = selected ? 1 : 0
  if (record.linked === next) return
  try {
    await setCategoryItemLinked(linkCategoryId.value, record.id, selected)
    record.linked = next
    if (linkedOnly.value && !selected) {
      linkRecords.value = linkRecords.value.filter(item => item.id !== record.id)
      linkPagination.total = Math.max(0, linkPagination.total - 1)
    }
  } catch {
    await loadLinks()
  }
}

onMounted(loadData)
</script>

<style scoped>
.filter-bar {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
}
.filter-search {
  width: 220px;
}
.category-body {
  display: flex;
  min-height: 480px;
  background: #fff;
  border: 1px solid #f0f0f0;
  border-radius: 8px;
  overflow: hidden;
}
.category-panel {
  width: 200px;
  flex-shrink: 0;
  border-right: 1px solid #f0f0f0;
  padding: 16px 0;
  background: #fafafa;
  overflow-y: auto;
  max-height: calc(100vh - 180px);
}
.category-title {
  padding: 4px 20px 14px;
  font-weight: 600;
  color: #595959;
  font-size: 13px;
}
.category-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  padding: 11px 20px;
  cursor: pointer;
  color: #595959;
  font-size: 14px;
}
.category-item:hover {
  background: #f0f0f0;
}
.category-item.active {
  background: #fff;
  color: #1677ff;
  font-weight: 500;
  border-right: 2px solid #1677ff;
}
.category-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.category-count {
  color: #bfbfbf;
  font-size: 12px;
  flex-shrink: 0;
}
.category-item.active .category-count {
  color: #1677ff;
}
.list-area {
  flex: 1;
  min-width: 0;
  padding: 16px 20px 20px;
}
.list-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
}
.crumb {
  color: #8c8c8c;
  min-width: 0;
}
.crumb-link {
  cursor: pointer;
}
.crumb-link.current {
  color: #262626;
  font-weight: 600;
  cursor: default;
}
.crumb-sep {
  margin: 0 6px;
}
.current-meta {
  margin-bottom: 12px;
  color: #8c8c8c;
  font-size: 12px;
}
.merge-hint {
  margin-bottom: 12px;
  color: #595959;
}
.manage-list {
  border-top: 1px solid #f5f5f5;
}
.manage-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 11px 4px;
  border-bottom: 1px solid #f5f5f5;
  cursor: pointer;
}
.manage-item:hover {
  background: #fafafa;
}
.manage-main {
  flex: 1;
  min-width: 0;
}
.manage-name {
  color: #262626;
}
.parent-hint {
  margin-left: 8px;
  color: #bfbfbf;
  font-size: 12px;
}
.manage-actions {
  flex-shrink: 0;
}
@media (max-width: 768px) {
  .filter-search {
    width: 100%;
  }
  .category-body {
    flex-direction: column;
  }
  .category-panel {
    width: 100%;
    max-height: 220px;
    border-right: none;
    border-bottom: 1px solid #f0f0f0;
  }
  .list-head {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
