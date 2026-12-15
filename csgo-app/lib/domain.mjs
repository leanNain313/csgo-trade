// Use indexed access for older Android runtimes without Array.prototype.at.
export const last = items => items[items.length - 1]
export const WEARS = ['崭新出厂','略有磨损','久经沙场','破损不堪','战痕累累']
export const pad = n => String(n).padStart(2,'0')
export const date = (d = new Date()) => `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())}`
export const time = (d = new Date()) => `${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
export const timestamp = () => `${date()} ${time()}`
export const dateText = value => value ? String(value).replace('T',' ').slice(0,19) : '—'
export const yuan = (value, signed = false) => value == null || value === '' || !Number.isFinite(Number(value)) ? '—' : `${Number(value) < 0 ? '−' : (signed && Number(value) > 0 ? '+' : '')}¥${Math.abs(Number(value)).toLocaleString('en-US',{minimumFractionDigits:2,maximumFractionDigits:2})}`
export const tone = value => Number(value) > 0 ? 'gain' : Number(value) < 0 ? 'loss' : 'neutral'
export const rate = value => value == null ? '—' : `${Number(value).toFixed(2)}%`
export const positiveMoney = value => /^\d{1,9}(\.\d{1,2})?$/.test(String(value)) && Number(value) > 0
export const validFee = value => /^\d{1,3}(\.\d{1,2})?$/.test(String(value)) && Number(value) <= 100
export function buyPayload(row) {
  if (!Number.isSafeInteger(Number(row.item?.goodId)) || Number(row.item.goodId) <= 0 || Number(row.item.status) === 0) throw new Error('必须从系统目录点选饰品')
  if (!['普通','StatTrak'].includes(row.counterType) || !WEARS.includes(row.wearLevel)) throw new Error('请选择计数类型和磨损程度')
  if (!positiveMoney(row.price)) throw new Error('请输入大于零、最多两位小数的购入价')
  if (!row.transactionTime) throw new Error('请选择购入时间')
  return {goodId:Number(row.item.goodId),itemName:row.item.name,counterType:row.counterType,wearLevel:row.wearLevel,price:Number(row.price),transactionTime:row.transactionTime}
}
export const groupsKey = group => `${group.goodId || group.itemName}_${group.wearLevel || ''}`
export const categoriesIds = node => [node.id,...(node.children || []).flatMap(categoriesIds)].map(String)
export const itemCategories = item => [...(item.categoryIds || []),item.categoryL1Id,item.categoryL2Id].filter(x => x != null).map(String)
export const categoryMatch = (item,node) => !node || (node.id === 'other' ? !itemCategories(item).length : itemCategories(item).some(id => categoriesIds(node).includes(id)))
export function inventorySummary(groups) {
  const s={totalMarketValue:0,totalCost:0,totalPnl:null,itemCount:0,pricedCount:0}
  for(const group of groups){const count=Number(group.count || 0);s.itemCount+=count;s.totalCost+=Number(group.totalPurchasePrice || 0);if(group.currentPrice!=null){s.totalMarketValue+=Number(group.currentPrice)*count;s.pricedCount+=count}if(group.totalUnrealizedPnl!=null)s.totalPnl=(s.totalPnl ?? 0)+Number(group.totalUnrealizedPnl)}
  return {...s,pnlRate:s.totalCost>0 && s.totalPnl!=null ? s.totalPnl/s.totalCost*100:null}
}
export function countCategories(items,tree,weight=()=>1) {
  const sum=rows=>rows.reduce((n,item)=>n+Number(weight(item)),0)
  const result={all:sum(items),other:sum(items.filter(item=>categoryMatch(item,{id:'other'})))}
  const visit=nodes=>nodes.forEach(node=>{result[node.id]=sum(items.filter(item=>categoryMatch(item,node)));visit(node.children || [])})
  visit(tree);return result
}
export const cooldownHours = (value,now=Date.now()) => {
 const start=new Date(String(value || '').replace(' ','T')); if(!Number.isFinite(+start))return null
 start.setDate(start.getDate()+7); return Math.max(0,Math.ceil((+start-now)/3600000))
}
export function cooldownLabel(items) {
 const hrs=items.map(x=>cooldownHours(x.purchaseTime)).filter(x=>x!=null)
 if(!hrs.length)return '—';const rest=Math.max(...hrs);if(!rest)return 'CD 已好'
 return `${Math.floor(rest/24) ? `${Math.floor(rest/24)}天` : ''}${rest%24 ? `${rest%24}小时` : ''} CD`
}
export const youpin = id => id == null ? '' : `https://www.youpin898.com/market/goods-list?listType=20&templateId=${encodeURIComponent(id)}`
