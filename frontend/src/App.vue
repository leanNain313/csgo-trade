<template>
  <a-config-provider :locale="zhCN" :theme="currentTheme">
    <router-view />
  </a-config-provider>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import zhCN from 'ant-design-vue/es/locale/zh_CN'
import { appTheme, loginTheme } from '@/theme/antd'

const route = useRoute()
const currentTheme = computed(() => (route.path === '/login' ? loginTheme : appTheme))
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

#app {
  min-height: 100vh;
  background: #f0f2f5;
}

.category-cascader-popup .ant-cascader-menu {
  height: auto !important;
  max-height: min(70vh, 560px);
}
</style>
