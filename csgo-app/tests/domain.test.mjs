import test from 'node:test'
import assert from 'node:assert/strict'
import {buyPayload,inventorySummary,categoryMatch,countCategories,cooldownHours,positiveMoney,validFee,yuan} from '../lib/domain.mjs'

const row={price:'21.35',counterType:'普通',wearLevel:'崭新出厂',transactionTime:'2026-12-15 10:00:00'}
test('购入只接受点选后的目录项；同名规格保留各自 goodId',()=>{
 assert.throws(()=>buyPayload({...row,itemName:'饰品'}),/系统目录/)
 assert.throws(()=>buyPayload({...row,item:{name:'饰品',goodId:1,status:0}}),/系统目录/)
 assert.equal(buyPayload({...row,item:{name:'饰品',goodId:1,status:1}}).goodId,1)
 assert.deepEqual(buyPayload({...row,item:{name:'饰品',goodId:2,status:1}}),{...row,itemName:'饰品',goodId:2,price:21.35})
 assert.throws(()=>buyPayload({...row,item:{goodId:2},price:'0'}),/购入价/)
})
test('没有市价不参与市值与浮动盈亏计算',()=>{
 const result=inventorySummary([{count:2,currentPrice:20,totalPurchasePrice:38,totalUnrealizedPnl:2},{count:1,currentPrice:null,totalPurchasePrice:8}])
 assert.deepEqual(result,{totalMarketValue:40,totalCost:46,totalPnl:2,itemCount:3,pricedCount:2,pnlRate:2/46*100})
 assert.equal(inventorySummary([{count:2,totalPurchasePrice:5}]).totalPnl,null)
 assert.equal(yuan(null),'—');assert.equal(yuan(0),'¥0.00')
})
test('分类分组包含子分类，并区分其他',()=>{
 const tree=[{id:1,children:[{id:2}]}],items=[{categoryL2Id:2,count:3},{count:1}]
 assert.equal(categoryMatch(items[0],tree[0]),true)
 assert.deepEqual(countCategories(items,tree,r=>r.count),{all:4,other:1,1:3,2:3})
})
test('金额、费率和冷却输入边界',()=>{
 for(const v of ['0','-1','abc','3.456','1e2']) assert.equal(positiveMoney(v),false)
 assert.equal(positiveMoney('0.01'),true);assert.equal(validFee('0'),true);assert.equal(validFee('100.01'),false)
 assert.equal(cooldownHours('2026-12-14 10:00:00',+new Date(2026,11,15,10)),144)
})
