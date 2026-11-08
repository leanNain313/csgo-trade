import { ref, computed, onUnmounted } from 'vue'
import { message } from 'ant-design-vue'
import { getGroupedInventory, refreshPrices } from '@/api/price'
import { getCategoryTree } from '@/api/itemCategory'
import {
  categoryMenuItems,
  countByCategory,
  filterInventoryGroups,
  indexCategories
} from '@/utils/itemCategory'
import type { InventoryGroupVO, ItemCategoryVO } from '@/types'

export const ALL_CATEGORY_KEY = 'all'
export const OTHER_CATEGORY_KEY = 'other'

export function useInventoryData() {
  const allGroups = ref<InventoryGroupVO[]>([])
  const displayGroups = ref<InventoryGroupVO[]>([])
  const categoryTree = ref<ItemCategoryVO[]>([])
  const searchName = ref('')
  const filterKeyword = ref('')
  const loading = ref(false)
  const refreshing = ref(false)
  const refreshCooling = ref(false)
  let refreshCooldownTimer: ReturnType<typeof setTimeout> | null = null
  const lastRefresh = ref('')
  const selectedCategoryKeys = ref<string[]>([ALL_CATEGORY_KEY])
  const categoryIndex = computed(() => indexCategories(categoryTree.value))
  const categoryCounts = computed(() => countByCategory(allGroups.value, categoryIndex.value))
  const categoryMenuList = computed(() => categoryMenuItems(categoryTree.value, categoryCounts.value))

  const summary = computed(() => {
    let totalMarketValue = 0
    let totalCost = 0
    let totalPnl = 0
    let itemCount = 0
    let hasPnl = false

    for (const g of displayGroups.value) {
      itemCount += g.count || 0
      totalCost += g.totalPurchasePrice || 0
      if (g.currentPrice != null) {
        totalMarketValue += g.currentPrice * g.count
      }
      if (g.totalUnrealizedPnl != null) {
        totalPnl += g.totalUnrealizedPnl
        hasPnl = true
      }
    }

    const pnlRate = totalCost > 0 && hasPnl ? (totalPnl / totalCost) * 100 : null
    return { totalMarketValue, totalCost, totalPnl, itemCount, pnlRate }
  })

  const applyFilters = () => {
    const key = selectedCategoryKeys.value[0] || ALL_CATEGORY_KEY
    const selectedIds = key !== ALL_CATEGORY_KEY && key !== OTHER_CATEGORY_KEY ? [Number(key)] : []
    let result = filterInventoryGroups(
      allGroups.value,
      categoryIndex.value,
      selectedIds,
      key === OTHER_CATEGORY_KEY
    )
    const keyword = filterKeyword.value.trim() || searchName.value.trim()
    if (keyword) {
      result = result.filter(g => g.itemName?.includes(keyword))
    }
    displayGroups.value = result
  }

  const loadData = async () => {
    loading.value = true
    try {
      if (!categoryTree.value.length) {
        categoryTree.value = await getCategoryTree()
      }
      allGroups.value = await getGroupedInventory({})
      const pricedAt = latestInventoryPriceTime(allGroups.value)
      if (pricedAt) {
        lastRefresh.value = pricedAt
      }
      applyFilters()
      return allGroups.value
    } finally {
      loading.value = false
    }
  }

  const applyCategoryFilter = (key: string) => {
    selectedCategoryKeys.value = [key]
    applyFilters()
  }

  const handleFilter = () => {
    filterKeyword.value = searchName.value
    applyFilters()
  }

  const resetFilter = () => {
    searchName.value = ''
    filterKeyword.value = ''
    selectedCategoryKeys.value = [ALL_CATEGORY_KEY]
    applyFilters()
  }

  const startRefreshCooldown = () => {
    refreshCooling.value = true
    if (refreshCooldownTimer) {
      clearTimeout(refreshCooldownTimer)
    }
    refreshCooldownTimer = setTimeout(() => {
      refreshCooling.value = false
    }, 5000)
  }

  const handleRefreshPrice = async () => {
    if (refreshing.value || refreshCooling.value) {
      return
    }
    startRefreshCooldown()
    refreshing.value = true
    try {
      const res = await refreshPrices()
      if (res.groups) {
        allGroups.value = res.groups
      } else {
        await loadData()
      }
      if (res.priceUpdatedAt) {
        lastRefresh.value = res.priceUpdatedAt
      } else {
        const pricedAt = latestInventoryPriceTime(allGroups.value)
        if (pricedAt) {
          lastRefresh.value = pricedAt
        }
      }
      applyFilters()
      message.success(res.refreshedCount > 0 ? `已刷新 ${res.refreshedCount} 个饰品市价` : '市价已刷新')
    } catch {
      return
    } finally {
      refreshing.value = false
    }
  }

  onUnmounted(() => {
    if (refreshCooldownTimer) {
      clearTimeout(refreshCooldownTimer)
    }
  })

  return {
    allGroups,
    displayGroups,
    categoryTree,
    searchName,
    loading,
    refreshing,
    refreshCooling,
    lastRefresh,
    selectedCategoryKeys,
    categoryCounts,
    categoryMenuItems: categoryMenuList,
    summary,
    loadData,
    applyCategoryFilter,
    handleFilter,
    resetFilter,
    handleRefreshPrice
  }
}

/** 取各组市价缓存时间里最新的一条，避免第一组没有价格时页面显示成未刷新。 */
export function latestInventoryPriceTime(groups: { priceUpdatedAt?: string | null }[]) {
  let latest = ''
  for (const group of groups) {
    const time = group.priceUpdatedAt ? String(group.priceUpdatedAt) : ''
    if (time > latest) {
      latest = time
    }
  }
  return latest
}

export function formatInventoryMoney(val?: number | null) {
  if (val == null || Number.isNaN(val)) return '-'
  return Number(val).toFixed(2)
}

export function getInventoryPnlRate(group: Pick<InventoryGroupVO, 'totalUnrealizedPnl' | 'totalPurchasePrice'>) {
  const pnl = group.totalUnrealizedPnl
  const cost = group.totalPurchasePrice
  if (pnl == null || cost == null || Number(cost) === 0) return null
  return (Number(pnl) / Number(cost)) * 100
}

export function formatInventoryPnlRate(group: Pick<InventoryGroupVO, 'totalUnrealizedPnl' | 'totalPurchasePrice'>) {
  const rate = getInventoryPnlRate(group)
  if (rate == null || Number.isNaN(rate)) return '-'
  return `${rate >= 0 ? '+' : ''}${rate.toFixed(2)}%`
}

export function inventoryPnlColor(val: number) {
  return val >= 0 ? '#cf1322' : '#3f8600'
}
