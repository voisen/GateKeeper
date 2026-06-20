import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'
import { fileURLToPath, URL } from 'node:url'


export default defineConfig(() => {
  return {
    base: './',
    plugins: [
      vue(),
      AutoImport({
        resolvers: [ElementPlusResolver()],
      }),
      Components({
        resolvers: [ElementPlusResolver()],
      }),
    ],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url)),
      },
    },
    server: {
      port: 5173,
      proxy: {
        '/gatekeeper-admin': {
          target: "http://localhost:8080",
          changeOrigin: true,
          secure: false,
        },
      },
    },
    build: {
      chunkSizeWarningLimit: 1200,
      rolldownOptions: {
        onLog(level, log, defaultHandler) {
          // @vueuse/core 14.3.0: misplaced #__PURE__ annotations incompatible with Rolldown (vueuse/vueuse#5446)
          if (log.code === 'INVALID_ANNOTATION') {
            return
          }
          defaultHandler(level, log)
        },
        output: {
          codeSplitting: {
            groups: [
              {
                name: 'echarts',
                test: /node_modules[\\/]echarts/,
                priority: 30,
              },
              {
                name: 'xterm',
                test: /node_modules[\\/]@xterm/,
                priority: 30,
              },
              {
                name: 'element-plus',
                test: /node_modules[\\/]element-plus/,
                priority: 20,
              },
            ],
          },
        },
      },
    },
  }
})
