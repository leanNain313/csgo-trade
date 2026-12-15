from playwright.sync_api import sync_playwright,expect
import os,urllib.parse,re
from pathlib import Path
expect.set_options(timeout=12000)
origin=os.getenv('CSGO_H5_URL','http://127.0.0.1:4175').rstrip('/')
screenshots=os.getenv('CSGO_SMOKE_SCREENSHOTS')
user={'token':'fixture-token','username':'fixture','permissions':['fund:attention:use']}
item={'goodId':501,'name':'AWP | 系统选品','marketHashName':'AWP | Test (Minimal Wear)','wearLevel':'略有磨损','status':1,'categoryL2Id':2}
holding={**item,'id':301,'itemName':item['name'],'purchaseTime':'2026-12-13 10:00:00','purchasePrice':100,'currentPrice':125}
group={**holding,'count':1,'items':[holding],'totalPurchasePrice':100,'avgPurchasePrice':100,'totalUnrealizedPnl':25}
variant={**item,'goodId':502,'marketHashName':'AWP | Test (Field-Tested)','wearLevel':'久经沙场'}
second={**holding,'id':302}
legacy={**holding,'id':303,'goodId':None,'itemName':'历史未绑定饰品'}
trade={'id':601,'itemId':301,'itemName':item['name'],'transactionType':'BUY','price':100,'counterType':'普通','wearLevel':'略有磨损','transactionTime':'2026-12-13 10:00:00'}
stats={'totalPurchase':100,'totalSell':0,'totalProfit':0,'totalProfitRate':0,'inventoryValue':125,'purchaseChart':[{'date':'2026-12-13','value':100}]}
profile={'principal':200,'totalAmount':225,'remainingPrincipal':100,'inventoryMarketValue':125,'inventoryCount':1,'pricedCount':1,'principalLogs':[]}
writes=[]; calls=[]; errs=[]
with sync_playwright() as p:
 b=p.chromium.launch(); g=b.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True);g.set_default_timeout(10000)
 state={'expired':False,'forbidden':False,'sold':False,'sell_conflict':False,'bound':False}
 # Older Android WebViews lack Array.prototype.at.
 g.add_init_script('delete Array.prototype.at')
 g.on('pageerror',lambda e:(errs.append(str(e)),print('PAGE ERROR',e)))
 def mock(route):
  request=route.request; url=urllib.parse.urlparse(request.url); path=url.path.removeprefix('/api'); method=request.method;calls.append((method,path))
  if method!='GET':writes.append((method,path,request.post_data_json if request.post_data else None))
  data={'/user/login':user,'/user/me':user,'/user/register':user,'/item-category/tree':[{'id':1,'categoryName':'步枪','children':[{'id':2,'categoryName':'狙击步枪'}]}],'/item-type/list':[{'id':10,'typeName':'狙击枪'}],'/price/inventory/grouped':[group],'/market-item/suggest':[item],'/transaction/page':{'records':[trade],'pages':1,'total':1},'/statistics':stats,'/profile/overview':profile,'/statistics/profit-calendar':[],'/statistics/unrealized-calendar':[],'/admin/fund-attention/items':[{'youpinId':701,'commodityName':'求购饰品样本','userCount':1,'categoryL2Id':2}],'/admin/fund-attention/items/701/users':[{'youpinUserId':801,'shopName':'测试店铺','hitCount':1}],'/admin/fund-attention/items/701/users/801/records':[{'id':901,'purchasePrice':20,'commodityName':'逐次记录样本','purchaseQuantity':1}],'/item-kline':{'points':[{'time':1797300000000,'open':20,'close':25,'high':29,'low':18,'volume':3}],'hasMore':False},'/profile/principal':profile}.get(path)
  query=urllib.parse.parse_qs(url.query)
  if path=='/market-item/suggest':
   keyword=query.get('keyword',[''])[0]
   if keyword=='slow':state['pending_search']=route;return
   data=[item,variant] if keyword=='variant' else [item]
   if keyword=='variant' and (pending:=state.pop('pending_search',None)):
    route.fulfill(status=200,json={'code':200,'message':'OK','data':data})
    pending.fulfill(status=200,json={'code':200,'message':'OK','data':[{'goodId':503,'name':'过期搜索结果'}]});return
  if path=='/item/bind':state['bound']=True
  if path=='/price/inventory/grouped':
   stocked=[holding,second] if not state['sold'] else [second]
   if state['bound']:stocked.append({**holding,'id':303})
   data=[{**group,'count':len(stocked),'items':stocked}]
   if not state['bound']:data.append({**legacy,'count':1,'items':[legacy],'avgPurchasePrice':100})
  if path=='/item/sell' and state['sell_conflict']:
   state['sold']=True
   route.fulfill(status=200,json={'code':409,'message':'饰品已售出','data':None}); return
  if path=='/admin/fund-attention/items' and (state['expired'] or state['forbidden']):
   code=401 if state['expired'] else 403
   route.fulfill(status=code,json={'code':code,'message':'会话已过期' if code==401 else '无权限访问','data':None}); return
  route.fulfill(status=200,json={'code':200,'message':'OK','data':data})
 g.route(re.compile('^'+re.escape(origin)+'/api/'),mock)
 def screenshot(name):
  if screenshots:
   folder=Path(screenshots);folder.mkdir(parents=True,exist_ok=True)
   g.screenshot(path=folder/f'{name}.png')
 def btn(text):return g.locator('uni-button').filter(has_text=text).last
 def match(text):return g.get_by_text(text,exact=True).first
 def tab(text):g.locator('.dock-item').filter(has_text=re.compile(f'^{text}$')).click()
 def field(label,value): g.locator('uni-input').filter(has=g.locator(f'input')).and_(g.locator(f'[aria-label="{label}"]')).locator('input').fill(value)
 g.goto(origin);expect(match('登录管理系统')).to_be_visible();screenshot('login')
 g.locator('.segment').filter(has_text='注册').click();field('邮箱','test@example.invalid');btn('获取验证码').click();expect(g.get_by_text('验证码已发送，请查收邮件。')).to_be_visible();expect(btn('后重发')).to_have_attribute('disabled','true')
 g.locator('.segment').filter(has_text='忘记密码').click();expect(g.get_by_label('新密码')).to_be_visible();btn('获取验证码').click();expect(btn('后重发')).to_have_attribute('disabled','true');field('邮箱验证码','123456');field('新密码','12345678');btn('重置密码').click();expect(match('密码重置成功，请重新登录。')).to_be_visible()
 field('用户名','fixture');field('密码','12345678');btn(re.compile('^登录$')).click();expect(match('目前总金额')).to_be_visible();screenshot('home')
 btn('单个购入').click();btn('确认购入').click();expect(match('必须从系统目录点选饰品')).to_be_visible();assert not [x for x in writes if '/purchase' in x[1]]
 btn('选择系统饰品').click();g.locator('.search-box input').fill('AWP');expect(match(item['name'])).to_be_visible();g.locator('.catalog-row').first.click();expect(btn(item['name'])).to_be_visible();field('购入单价','104.30');btn('确认购入').click();expect(match('目前总金额')).to_be_visible();assert writes[-1][2]['goodId']==501
 btn('批量购入').click()
 btn('选择系统饰品').click()
 with g.expect_request(re.compile(r'/api/market-item/suggest\?keyword=slow')):g.locator('.search-box input').fill('slow')
 g.locator('.search-box input').fill('variant');expect(g.locator('.catalog-row')).to_have_count(2);expect(match('过期搜索结果')).to_have_count(0);g.locator('.catalog-row').last.click()
 btn(item['name']).click();g.get_by_label('返回',exact=True).click();expect(btn(item['name'])).to_be_visible()
 field('购入单价','100.00');btn('添加饰品').click();btn('确认购入').click();expect(match('必须从系统目录点选饰品')).to_be_visible();assert writes[-1][1]=='/item/purchase'
 btn('选择系统饰品').click();g.locator('.search-box input').fill('AWP');g.locator('.catalog-row').first.click();g.locator('[aria-label="购入单价"] input').last.fill('120');btn('确认购入').click();expect(match('目前总金额')).to_be_visible();assert [x['goodId'] for x in writes[-1][2]['items']]==[502,501]
 tab('库存');expect(match('库存总值')).to_be_visible();screenshot('inventory')
 g.get_by_label('选择分类').click();expect(g.get_by_role('dialog',name='筛选分类')).to_be_visible()
 g.locator('.rail-option').filter(has_text='步枪').click();g.locator('.category-chip').filter(has_text='狙击步枪').click();screenshot('category');g.get_by_label('取消分类筛选').click();expect(g.get_by_label('选择分类')).to_have_text('分类')
 g.get_by_label('选择分类').click();g.locator('.rail-option').filter(has_text='步枪').click();g.locator('.category-chip').filter(has_text='狙击步枪').click();btn(re.compile('^确定$')).click();expect(g.get_by_label('选择分类')).to_have_text('狙击步枪')
 g.get_by_label('选择分类').click();btn(re.compile('^重置$')).click();btn(re.compile('^确定$')).click();expect(g.get_by_label('选择分类')).to_have_text('分类')
 g.locator('.stock-group').filter(has_text='历史未绑定饰品').get_by_text('查看详情',exact=False).click()
 btn('绑定目录').click();g.locator('.search-box input').fill('AWP');g.locator('.catalog-row').first.click();expect(btn('查看饰品 K 线')).to_be_visible();assert writes[-1][2]=={'itemId':303,'goodId':501}
 btn('查看饰品 K 线').click();expect(g.get_by_text('开 ¥20.00',exact=False)).to_be_visible();g.get_by_label('返回',exact=True).click()
 g.locator('.line-row').filter(has_text='#301').get_by_text('售卖',exact=True).click();expect(match('只登记卖出流水，不会在平台上架。')).to_be_visible();assert g.get_by_text('预计到手',exact=True).is_visible();btn('确认售卖').click();btn(re.compile('^确认$')).click();g.wait_for_url('**/pages/item/index?*');assert writes[-1][2]['itemId']==301
 state['sell_conflict']=True
 g.locator('.line-row').filter(has_text='#301').get_by_text('售卖',exact=True).click();btn('确认售卖').click();btn(re.compile('^确认$')).click();expect(match('该库存已不可售卖')).to_be_visible();expect(btn('确认售卖')).to_have_attribute('disabled','true');btn('返回并重新选择库存').click();expect(g.locator('.line-row').filter(has_text='#301')).to_have_count(0);g.get_by_label('返回',exact=True).click()
 tab('交易');btn('从库存选择售卖').click();g.locator('uni-button.check').nth(0).click();g.locator('uni-button.check').nth(1).click();btn('确认选择 2 件').click();expect(match('批量售卖')).to_be_visible();field('统一售价','140');btn('应用到全部').click();btn('确认售卖').click();btn(re.compile('^确认$')).click();expect(match('选择库存')).to_be_visible();assert [x['itemId'] for x in writes[-1][2]['items']]==[302,303];g.get_by_label('返回',exact=True).click()
 g.locator('.trade-row').first.click();expect(btn('编辑记录')).to_be_visible();btn('编辑记录').click();field('交易价格','105');btn('保存修改').click();expect(match('交易流水')).to_be_visible();assert writes[-1][2]['id']==601
 g.locator('.trade-row').first.click();btn('删除记录').click();expect(match('删除该笔交易？')).to_be_visible();btn(re.compile('^确认$')).click();expect(match('交易流水')).to_be_visible();assert writes[-1][:2]==('DELETE','/transaction/601')
 tab('首页');btn('完整统计').click();expect(match('购入金额流水')).to_be_visible();expect(match('已实现盈亏日历')).to_be_visible();g.get_by_label('返回',exact=True).click()
 tab('求购');btn('求购饰品样本').click();btn('测试店铺').click();expect(match('逐次记录样本')).to_be_visible();g.get_by_label('返回',exact=True).click();g.get_by_label('返回',exact=True).click()
 tab('我的');expect(match('本金')).to_be_visible();expect(match('库存浮盈日历')).to_be_visible();btn('增加本金').click();field('金额','50');btn('确认调整').click();expect(btn('确认调整')).not_to_be_visible();assert writes[-1][2]['amount']==50
 btn('退出登录').click();btn(re.compile('^确认$')).click();expect(match('登录管理系统')).to_be_visible()
 g.locator('.segment').filter(has_text='注册').click();field('用户名','fixture');field('邮箱','test@example.invalid');field('邮箱验证码','123456');field('密码','12345678');btn('注册账号').click();expect(match('目前总金额')).to_be_visible();assert writes[-1][1]=='/user/register'
 g.set_viewport_size({'width':320,'height':640});assert g.evaluate('document.documentElement.scrollWidth')<=320
 state['forbidden']=True;tab('求购');expect(match('无权限访问')).to_be_visible();assert '/pages/watch/index' in g.url
 state['forbidden']=False;state['expired']=True;btn('重试').click();expect(match('登录管理系统')).to_be_visible();state['expired']=False;field('用户名','fixture');field('密码','12345678');btn(re.compile('^登录$')).click();expect(match('饰品求购排行')).to_be_visible();assert not errs,errs
 g.unroute_all(behavior='wait')
 b.close()
 print('H5 contract smoke passed: auth, expiry and permissions, single/batch buys and sales, conflicts, binding, K-line, edit/delete, statistics, watch, principal, and narrow viewport')
