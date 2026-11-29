import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

/**
 * Vite 构建配置
 *
 * 【零基础说明】Vite 是前端的"开发服务器 + 打包器"。
 * 开发时它负责热更新（改代码浏览器立刻刷新），打包时把 .vue/.ts 编译成浏览器能懂的 js。
 *
 * 【想改 X 该动哪里】
 * - 想换后端地址          → 改 server.proxy.target
 * - 想换前端启动端口      → 改 server.port
 * - 想改 @ 路径别名指向    → 改 resolve.alias
 */
export default defineConfig({
  plugins: [vue()],

  resolve: {
    alias: {
      // 让代码里可以用 import xxx from '@/utils/request' 代替 '../../../utils/request'
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },

  server: {
    port: 5173,
    open: false,
    // 代理：前端请求 /api/xxx 时，开发服务器会转发给后端 8080 端口，
    // 这样开发阶段就不存在"跨域"问题，也不用在前端写死后端 IP。
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
})
