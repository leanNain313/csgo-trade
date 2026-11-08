export interface CategoryNode {
  id: number
  parentId?: number | null
  categoryName: string
  children?: CategoryNode[]
}

export interface CategoryIndex {
  parentOf: Map<number, number | null | undefined>
  childrenOf: Map<number, number[]>
  labelOf: Map<number, string>
}

/** 把分类树摊平，标签带上级名称，并记下父子关系供筛选展开。 */
export function indexCategories(tree: CategoryNode[]): CategoryIndex {
  const parentOf = new Map<number, number | undefined>()
  const childrenOf = new Map<number, number[]>()
  const labelOf = new Map<number, string>()
  const walk = (nodes: CategoryNode[], parentLabel?: string) => {
    for (const node of nodes) {
      parentOf.set(node.id, node.parentId)
      const label = parentLabel ? `${parentLabel} / ${node.categoryName}` : node.categoryName
      labelOf.set(node.id, label)
      childrenOf.set(node.id, (node.children || []).map(child => child.id))
      if (node.children?.length) {
        walk(node.children, label)
      }
    }
  }
  walk(tree)
  return { parentOf, childrenOf, labelOf }
}

export interface CascaderOption {
  value: number
  label: string
  children?: CascaderOption[]
}

/** 一级、二级及更深分类的级联选项。没有下级时不带 children，才能被选成叶子。 */
export function cascaderOptions(tree: CategoryNode[]): CascaderOption[] {
  return tree.map(node => {
    const children = node.children?.length ? cascaderOptions(node.children) : undefined
    return { value: node.id, label: node.categoryName, children }
  })
}

/** 级联路径的最后一级，没有选择时为空。 */
export function cascaderLeafId(path?: number[]) {
  if (!path?.length) return undefined
  return path[path.length - 1]
}

/** 选中分类加上它的全部下级。 */
export function expandDescendants(childrenOf: Map<number, number[]>, selected: number[]) {
  const expanded = new Set<number>()
  const stack = [...selected]
  while (stack.length) {
    const id = stack.pop()
    if (id == null || expanded.has(id)) continue
    expanded.add(id)
    for (const childId of childrenOf.get(id) || []) stack.push(childId)
  }
  return expanded
}

/** 饰品直接关联的分类，再向上算到各级上级，一件饰品每个分类只计一次。 */
export function ancestorHits(parentOf: Map<number, number | null | undefined>, directIds: number[]) {
  const hits = new Set<number>()
  for (const id of directIds) {
    let current: number | null | undefined = id
    const guard = new Set<number>()
    while (current != null && !guard.has(current)) {
      guard.add(current)
      hits.add(current)
      current = parentOf.get(current)
    }
  }
  return hits
}

export function directCategoryIds(group: {
  categoryIds?: number[] | null
  categoryL1Id?: number | null
  categoryL2Id?: number | null
}) {
  if (group.categoryIds) return group.categoryIds
  const ids: number[] = []
  if (group.categoryL2Id != null) ids.push(group.categoryL2Id)
  if (group.categoryL1Id != null && !ids.includes(group.categoryL1Id)) ids.push(group.categoryL1Id)
  return ids
}

export function countByCategory<T extends {
  count?: number
  categoryIds?: number[]
  categoryL1Id?: number
  categoryL2Id?: number
}>(groups: T[], index: CategoryIndex) {
  const counts: Record<string, number> = { all: 0, other: 0 }
  for (const group of groups) {
    const amount = group.count || 0
    counts.all += amount
    const direct = directCategoryIds(group)
    if (!direct.length) {
      counts.other += amount
      continue
    }
    for (const id of ancestorHits(index.parentOf, direct)) {
      const key = String(id)
      counts[key] = (counts[key] || 0) + amount
    }
  }
  return counts
}

/** 多个分类是「或」。未分类表示没有任何关联，可与选中分类同时生效。 */
export function filterInventoryGroups<T extends {
  categoryIds?: number[]
  categoryL1Id?: number
  categoryL2Id?: number
}>(groups: T[], index: CategoryIndex, selectedIds: number[], includeUncategorized: boolean) {
  if (!selectedIds.length && !includeUncategorized) return groups
  const expanded = expandDescendants(index.childrenOf, selectedIds)
  return groups.filter(group => {
    const direct = directCategoryIds(group)
    const hit = direct.some(id => expanded.has(id))
    const other = direct.length === 0
    if (selectedIds.length && includeUncategorized) return hit || other
    if (includeUncategorized) return other
    return hit
  })
}

/** 库存侧栏只列有件数的一级分类。 */
export function categoryMenuItems(tree: CategoryNode[], counts: Record<string, number>) {
  return tree
    .map(node => ({
      id: node.id,
      name: node.categoryName,
      count: counts[String(node.id)] || 0
    }))
    .filter(item => item.count > 0)
}

/** 编辑分类时，上级不能选自己和自己的下级。 */
export function parentCategoryOptions(tree: CategoryNode[], selfId?: number) {
  const index = indexCategories(tree)
  const blocked = selfId == null ? new Set<number>() : expandDescendants(index.childrenOf, [selfId])
  return [...index.labelOf.entries()]
    .filter(([id]) => !blocked.has(id))
    .map(([value, label]) => ({ value, label }))
}
