# 饰品交易与资产管理 · 移动端

饰品交易与资产管理系统的 uni-app + Vue 3 移动客户端，与 PC 端共用账号、权限和业务数据。包含首页、库存、交易、求购、我的，以及注册／找回密码；不导入原型数据，不做模拟兜底，不向第三方平台下单。个人中心仅含本金、变更记录、库存浮盈日历及退出登录。

## 本地运行

1. 使用 JDK 17+ 启动仓库里的 Spring Boot 后端（见 `backend/启动说明.txt`），默认端口 `8080`。运行前确认使用预期的开发数据源；注册、买卖和资金调整请只操作专用测试账号，验证码发送使用可收信的测试邮箱。
2. **H5**：用 HBuilderX 导入 `csgo-app`，选择「运行到浏览器」。开发代理由 `manifest.json` 的 `h5.devServer` 配置，将 `/api` 发到 `http://127.0.0.1:8080`。发布 H5 时按同源 `/api` 部署，或为 `VITE_H5_API_ORIGIN` 配置接口源并确认服务端允许该来源。
3. **Android**：连接 USB 测试手机，执行 `adb reverse tcp:8080 tcp:8080`，用 HBuilderX 运行到 Android App。开发运行默认请求设备上的 `http://127.0.0.1:8080`，由 ADB 转发到电脑。可在项目的 `.env.local` 配置 `VITE_APP_API_ORIGIN`；打包发布时必须配置 HTTPS 地址，不默认连本机。iOS 预览使用该设备可达的接口地址及对应签名。

## 功能与接口

- 登录、注册、发送验证码、忘记密码、当前用户：`/user`；共用账号和权限，移动端独立保存已有服务端会话凭证。
- 选品：`/market-item/suggest`、`/item-category/tree`。只允许点选搜索返回的系统目录条目，提交具体 `goodId`。不调用管理员目录分页接口。
- 库存与交易：`/price`、`/item`、`/transaction`、`/item-kline`。写入后从服务端重新获取数据，不以本机计算覆盖后端结果。
- 首页、统计、个人资金：`/statistics`、`/profile`。已实现盈亏与库存浮盈使用两个独立的日历接口。
- 求购：`/admin/fund-attention` 的现有只读接口，要求 PC 同款权限。

## 测试

- `node --test tests/domain.test.mjs`：目录选品约束、无报价、分类与基础金额校验。
- 本机真实联调：用 PC 测试账号登录 H5 和 App。通过移动端登记买卖，在 PC 重新查询；核对库存、本金、费用、统计、日历和求购。注册与找回密码需要实际收取验证码。
- 浏览器契约烟测：H5 预览启动后执行 `python tests/h5-smoke.py`（需 Python Playwright 与 Chromium，可用 `CSGO_H5_URL` 覆盖默认 `http://127.0.0.1:4175`）。脚本拦截浏览器请求，不写真实数据，不代替上述真实联调。
