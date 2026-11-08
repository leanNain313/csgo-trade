import { theme } from 'ant-design-vue'
import type { ThemeConfig } from 'ant-design-vue/es/config-provider/context'

/**
 * 主题只能由 App.vue 的根 ConfigProvider 提供。
 * ant-design-vue 会把 ConfigProvider 的 theme 写入模块级全局变量
 * （theme/internal.ts 的 globalDesignTokenApi），若在路由组件里单独挂主题，
 * 组件卸载后该主题依然会作为全局兜底生效，污染后续页面。
 */
export const appTheme: ThemeConfig = {}

export const loginTheme: ThemeConfig = {
  algorithm: theme.darkAlgorithm,
  token: {
    colorPrimary: '#8ec9f5',
    colorTextLightSolid: '#071018',
    colorBgContainer: '#0c1320',
    colorBorder: 'rgba(173, 208, 255, 0.28)',
    borderRadius: 2,
    fontFamily: '"PingFang SC", "Hiragino Sans GB", "Microsoft YaHei", "Noto Sans SC", sans-serif'
  }
}
