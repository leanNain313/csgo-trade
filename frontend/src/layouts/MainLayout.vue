<template>
  <a-layout class="app-layout">
    <a-drawer
      v-model:open="drawerVisible"
      placement="left"
      :closable="false"
      :width="250"
      :body-style="{ padding: 0 }"
      class="mobile-drawer"
    >
      <div class="sider-inner">
        <div class="logo">CS:GO 交易</div>
        <a-menu
          v-model:selectedKeys="selectedKeys"
          v-model:openKeys="openKeys"
          theme="dark"
          mode="inline"
          class="sider-menu"
          @click="handleMenuClick"
        >
          <a-menu-item key="/statistics">
            <BarChartOutlined />
            <span>数据统计</span>
          </a-menu-item>
          <a-sub-menu key="analysis-menu">
            <template #title>
              <LineChartOutlined />
              <span>数据分析</span>
            </template>
            <a-menu-item key="/market">大盘行情</a-menu-item>
            <a-menu-item key="/item-monitor">饰品监控</a-menu-item>
          </a-sub-menu>
          <a-menu-item key="/batch-sell">
            <InboxOutlined />
            <span>库存</span>
          </a-menu-item>
          <a-sub-menu key="purchase-menu">
            <template #title>
              <ShoppingCartOutlined />
              <span>饰品购入</span>
            </template>
            <a-menu-item key="/purchase">单个购入</a-menu-item>
            <a-menu-item key="/batch-purchase">批量购入</a-menu-item>
          </a-sub-menu>
          <a-menu-item key="/transactions">
            <UnorderedListOutlined />
            <span>交易记录</span>
          </a-menu-item>
          <a-menu-item key="/member">
            <CrownOutlined />
            <span>会员中心</span>
          </a-menu-item>
          <a-menu-item v-if="can('openapi:self')" key="/open-api/tokens">
            <ApiOutlined />
            <span>我的开放令牌</span>
          </a-menu-item>
          <a-menu-item key="/profile">
            <UserOutlined />
            <span>个人中心</span>
          </a-menu-item>
          <a-menu-item v-if="isAdminUser" key="/operation-logs">
            <FileTextOutlined />
            <span>操作日志</span>
          </a-menu-item>
          <a-sub-menu v-if="isAdminUser" key="open-platform-menu">
            <template #title>
              <ApiOutlined />
              <span>开放平台</span>
            </template>
            <a-menu-item key="/open-platform/apis">接口管理</a-menu-item>
            <a-menu-item key="/open-platform/docs">接口文档</a-menu-item>
            <a-menu-item key="/open-platform/tokens">令牌管理</a-menu-item>
            <a-menu-item key="/open-platform/ip-whitelist">IP 白名单</a-menu-item>
            <a-menu-item key="/open-platform/call-logs">调用日志</a-menu-item>
          </a-sub-menu>
          <a-sub-menu v-if="isAdminUser" key="admin-menu">
            <template #title>
              <ControlOutlined />
              <span>系统控制台</span>
            </template>
            <a-menu-item key="/admin/cache">缓存管理</a-menu-item>
            <a-menu-item key="/admin/jobs">定时任务</a-menu-item>
            <a-menu-item key="/admin/third-party-apis">第三方接口监控</a-menu-item>
            <a-menu-item key="/admin/tasks">任务中心</a-menu-item>
            <a-menu-item v-if="can('member:plan:manage')" key="/admin/member-plans">会员权益管理</a-menu-item>
            <a-menu-item v-if="can('member:code:manage')" key="/admin/member-codes">兑换码管理</a-menu-item>
            <a-menu-item v-if="can('pay:order:manage') || can('pay:config:manage')" key="/admin/payments">支付管理</a-menu-item>
            <a-menu-item v-if="can('system:role:manage')" key="/admin/roles">角色权限</a-menu-item>
            <a-menu-item key="/users">用户管理</a-menu-item>
            <a-menu-item key="/market-items">饰品目录</a-menu-item>
            <a-menu-item key="/admin/item-watch">平台饰品关注</a-menu-item>
            <a-menu-item key="/item-types">分类管理</a-menu-item>
          </a-sub-menu>
        </a-menu>
        <SidebarUserPanel :user="currentUser" @logout="handleLogout" />
      </div>
    </a-drawer>

    <a-layout-sider
      :width="220"
      :collapsible="false"
      class="desktop-sider"
    >
      <div class="sider-inner">
        <div class="logo">CS:GO 交易</div>
        <a-menu
          v-model:selectedKeys="selectedKeys"
          v-model:openKeys="openKeys"
          theme="dark"
          mode="inline"
          class="sider-menu"
          @click="handleMenuClick"
        >
          <a-menu-item key="/statistics">
            <BarChartOutlined />
            <span>数据统计</span>
          </a-menu-item>
          <a-sub-menu key="analysis-menu">
            <template #title>
              <LineChartOutlined />
              <span>数据分析</span>
            </template>
            <a-menu-item key="/market">大盘行情</a-menu-item>
            <a-menu-item key="/item-monitor">饰品监控</a-menu-item>
          </a-sub-menu>
          <a-menu-item key="/batch-sell">
            <InboxOutlined />
            <span>库存</span>
          </a-menu-item>
          <a-sub-menu key="purchase-menu">
            <template #title>
              <ShoppingCartOutlined />
              <span>饰品购入</span>
            </template>
            <a-menu-item key="/purchase">单个购入</a-menu-item>
            <a-menu-item key="/batch-purchase">批量购入</a-menu-item>
          </a-sub-menu>
          <a-menu-item key="/transactions">
            <UnorderedListOutlined />
            <span>交易记录</span>
          </a-menu-item>
          <a-menu-item key="/member">
            <CrownOutlined />
            <span>会员中心</span>
          </a-menu-item>
          <a-menu-item v-if="can('openapi:self')" key="/open-api/tokens">
            <ApiOutlined />
            <span>我的开放令牌</span>
          </a-menu-item>
          <a-menu-item key="/profile">
            <UserOutlined />
            <span>个人中心</span>
          </a-menu-item>
          <a-menu-item v-if="isAdminUser" key="/operation-logs">
            <FileTextOutlined />
            <span>操作日志</span>
          </a-menu-item>
          <a-sub-menu v-if="isAdminUser" key="open-platform-menu">
            <template #title>
              <ApiOutlined />
              <span>开放平台</span>
            </template>
            <a-menu-item key="/open-platform/apis">接口管理</a-menu-item>
            <a-menu-item key="/open-platform/docs">接口文档</a-menu-item>
            <a-menu-item key="/open-platform/tokens">令牌管理</a-menu-item>
            <a-menu-item key="/open-platform/ip-whitelist">IP 白名单</a-menu-item>
            <a-menu-item key="/open-platform/call-logs">调用日志</a-menu-item>
          </a-sub-menu>
          <a-sub-menu v-if="isAdminUser" key="admin-menu">
            <template #title>
              <ControlOutlined />
              <span>系统控制台</span>
            </template>
            <a-menu-item key="/admin/cache">缓存管理</a-menu-item>
            <a-menu-item key="/admin/jobs">定时任务</a-menu-item>
            <a-menu-item key="/admin/third-party-apis">第三方接口监控</a-menu-item>
            <a-menu-item key="/admin/tasks">任务中心</a-menu-item>
            <a-menu-item v-if="can('pay:order:manage') || can('pay:config:manage')" key="/admin/payments">支付管理</a-menu-item>
            <a-menu-item v-if="can('member:plan:manage')" key="/admin/member-plans">会员权益管理</a-menu-item>
            <a-menu-item v-if="can('member:code:manage')" key="/admin/member-codes">兑换码管理</a-menu-item>
            <a-menu-item v-if="can('system:role:manage')" key="/admin/roles">角色权限</a-menu-item>
            <a-menu-item key="/users">用户管理</a-menu-item>
            <a-menu-item key="/market-items">饰品目录</a-menu-item>
            <a-menu-item key="/admin/item-watch">平台饰品关注</a-menu-item>
            <a-menu-item key="/item-types">分类管理</a-menu-item>
          </a-sub-menu>
        </a-menu>
        <SidebarUserPanel :user="currentUser" @logout="handleLogout" />
      </div>
    </a-layout-sider>

    <a-layout class="main-area">
      <a-layout-header class="header">
        <a-button type="text" class="mobile-menu-btn" @click="drawerVisible = true">
          <MenuOutlined style="font-size: 20px;" />
        </a-button>
        <h2 v-if="!route.meta.fullBleed" class="header-title">{{ currentTitle }}</h2>
        <div class="header-extra">
          <TaskDrawer v-if="isAdminUser" />
        </div>
      </a-layout-header>
      <a-layout-content :class="['content', 'scroll-content', { 'content-full': route.meta.fullBleed }]">
        <div :class="['content-wrapper', { 'content-wrapper-full': route.meta.fullBleed }]">
          <router-view />
        </div>
      </a-layout-content>
    </a-layout>
    <LoginInfoBanner />
  </a-layout>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { Modal } from 'ant-design-vue'
import {
  BarChartOutlined,
  LineChartOutlined,
  ShoppingCartOutlined,
  UnorderedListOutlined,
  MenuOutlined,
  FileTextOutlined,
  ControlOutlined,
  InboxOutlined,
  ApiOutlined,
  UserOutlined,
  CrownOutlined
} from '@ant-design/icons-vue'
import { getUser, logout, isAdmin, setUser, type AuthUser } from '@/utils/auth'
import { getCurrentUser } from '@/api/user'
import SidebarUserPanel from '@/components/SidebarUserPanel.vue'
import LoginInfoBanner from '@/components/LoginInfoBanner.vue'
import TaskDrawer from '@/components/TaskDrawer.vue'

const router = useRouter()
const route = useRoute()
const drawerVisible = ref(false)
const selectedKeys = ref<string[]>([route.path])
const openKeys = ref<string[]>(route.path.startsWith('/open-platform') ? ['open-platform-menu'] : [])
const currentUser = ref<AuthUser | null>(null)

const isAdminUser = computed(() => currentUser.value?.role === 'ADMIN' || isAdmin())
const currentTitle = computed(() => route.meta.title as string || '')

/** 菜单权限判断跟随 currentUser，登录后拉到最新权限会自动刷新菜单 */
const can = (permission?: string) => {
  if (!permission) return true
  const user = currentUser.value
  if (!user) return false
  if (user.role === 'ADMIN') return true
  if (!user.permissions) return true
  return user.permissions.includes(permission)
}

watch(() => route.path, (newPath) => {
  selectedKeys.value = [newPath === '/sell' ? '/batch-sell' : newPath]
  if (newPath.startsWith('/open-platform') && !openKeys.value.includes('open-platform-menu')) {
    openKeys.value = [...openKeys.value, 'open-platform-menu']
  }
  if (newPath.startsWith('/admin') && !openKeys.value.includes('admin-menu')) {
    openKeys.value = [...openKeys.value, 'admin-menu']
  }
  drawerVisible.value = false
})

const handleMenuClick = ({ key }: { key: string }) => {
  if (key.startsWith('/')) {
    router.push(key)
  }
}

const handleLogout = () => {
  Modal.confirm({
    title: '确认退出',
    content: '确定要退出登录吗？',
    onOk: () => {
      logout()
      router.push('/login')
    }
  })
}

const loadUser = async () => {
  const cached = getUser()
  if (cached) {
    currentUser.value = cached
  }
  try {
    const profile = await getCurrentUser()
    const user: AuthUser = {
      id: profile.id,
      username: profile.username,
      email: profile.email,
      role: profile.role || 'USER',
      memberLevel: profile.memberLevel || 'FREE',
      memberExpireTime: profile.memberExpireTime,
      roles: profile.roles || [],
      permissions: profile.permissions || []
    }
    currentUser.value = user
    if (cached?.token) {
      setUser({ ...user, token: cached.token })
    }
  } catch {
    currentUser.value = cached
  }
}

onMounted(loadUser)
</script>

<style scoped>
.app-layout {
  height: 100vh;
  overflow: hidden;
}

.main-area {
  flex: 1;
  min-width: 0;
  height: 100vh;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.desktop-sider {
  flex: 0 0 220px !important;
  max-width: 220px !important;
  min-width: 220px !important;
  height: 100vh;
  overflow: hidden;
}

.sider-inner {
  display: flex;
  flex-direction: column;
  height: 100vh;
}

.logo {
  height: 32px;
  margin: 16px;
  color: #fff;
  font-size: 18px;
  font-weight: bold;
  text-align: center;
  flex-shrink: 0;
}

.sider-menu {
  flex: 1;
  overflow-y: auto;
  border-right: none !important;
  scrollbar-width: none;
  -ms-overflow-style: none;
}

.sider-menu::-webkit-scrollbar {
  display: none;
}

.header {
  background: #fff;
  padding: 0 16px;
  display: flex;
  align-items: center;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  min-height: 64px;
  flex-shrink: 0;
  z-index: 1;
}

.scroll-content {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
}

.content {
  margin: 16px;
}

.content-wrapper {
  padding: 16px;
  background: #fff;
  min-height: 360px;
  border-radius: 8px;
}

.content-wrapper-full {
  padding: 0;
  background: transparent;
  border-radius: 0;
  min-height: auto;
  box-shadow: none;
}

.content-full {
  margin: 0;
}

.header-title {
  margin: 0;
  font-size: 18px;
  flex: 1;
  text-align: center;
}

.header-extra {
  margin-left: auto;
  display: flex;
  align-items: center;
}

.mobile-menu-btn {
  display: none;
}

:deep(.desktop-sider .ant-layout-sider-children) {
  display: flex;
  flex-direction: column;
  height: 100%;
}

@media (max-width: 768px) {
  .desktop-sider {
    display: none !important;
  }

  .mobile-menu-btn {
    display: block;
  }

  .header-title {
    font-size: 16px;
  }

  .content {
    margin: 8px;
  }

  .content-wrapper {
    padding: 12px;
    border-radius: 4px;
  }
}

:deep(.mobile-drawer .ant-drawer-body) {
  background: #001529;
  padding: 0;
}

:deep(.mobile-drawer .ant-menu) {
  background: #001529;
}
</style>
