import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'


import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'


// https://vitejs.dev/config/
export default defineConfig({
  plugins: [vue(),
  AutoImport({
               resolvers: [ElementPlusResolver()],
             }),
  Components({
               resolvers: [ElementPlusResolver()],
             })
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    host: '0.0.0.0',
    port: process.env.FRONTEND_PORT || 3000,
    proxy: {
      '/api': {
        target: `http://${process.env.BACKEND_HOST || '127.0.0.1'}:8080`,
        changeOrigin: true,
        secure: false
      }
    }
  }
})
