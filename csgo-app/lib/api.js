import { request } from './request.js'
const get = (path,query,timeout) => request(path,{query,timeout})
const write = (path,data,method = 'POST',timeout) => request(path,{data,method,timeout})
const publicPost = (path,data,query) => request(path,{method:'POST',data,query,publicApi:true})
const normalizeTree = rows => (rows || []).map(node => ({...node,name:node.categoryName,children:normalizeTree(node.children)}))
export const api = {
  login: data => publicPost('/user/login',data), register: data => publicPost('/user/register',data),
  sendCode: (email,type) => publicPost('/user/send-code',undefined,{email,type}), resetPassword: data => publicPost('/user/reset-password',data),
  logout: () => write('/user/logout'),
  categories: () => get('/item-category/tree').then(normalizeTree), types: () => get('/item-type/list'),
  suggest: (keyword,categoryIds) => get('/market-item/suggest',{keyword,categoryIds,limit:30},30000),
  groups: query => get('/price/inventory/grouped',query,70000), refreshPrice: () => write('/price/refresh',undefined,'POST',70000),
  bind: (itemId,goodId) => write('/item/bind',{itemId,goodId},'PUT'),
  purchase: data => write('/item/purchase',data), batchPurchase: items => write('/item/batch-purchase',{items}),
  sell: data => write('/item/sell',data), batchSell: items => write('/item/batch-sell',{items}),
  trades: query => get('/transaction/page',query), edit: data => write('/item/transaction',data,'PUT'),
  remove: id => write(`/transaction/${encodeURIComponent(id)}`,undefined,'DELETE'),
  kline: (goodId,period,before) => get('/item-kline',{goodId,period,before,limit:300}),
  statistics: query => get('/statistics',query), realized: year => get('/statistics/profit-calendar',{year}),
  unrealized: year => get('/statistics/unrealized-calendar',{year}),
  profile: () => get('/profile/overview',undefined,70000), principal: data => write('/profile/principal',data,'POST',70000),
  watch: query => get('/admin/fund-attention/items',query),
  watchUsers: (id,query) => get(`/admin/fund-attention/items/${encodeURIComponent(id)}/users`,query),
  watchRecords: (id,shop,query) => get(`/admin/fund-attention/items/${encodeURIComponent(id)}/users/${encodeURIComponent(shop)}/records`,query)
}
