import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueJsx from '@vitejs/plugin-vue-jsx'
import { createSvgIconsPlugin } from 'vite-plugin-svg-icons'
import viteCompression from 'vite-plugin-compression'
import { nodePolyfills } from 'vite-plugin-node-polyfills'
import path from 'path'

function resolve(dir) {
  return path.resolve(process.cwd(), dir)
}

const name = 'JeeAgile 敏捷快速开发平台'

// 转义正则元字符，避免接口前缀含 '/'、'-' 等时拼接出错
function escapeRegExp(str) {
  return str.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
}

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd())
  return {
    // 开发环境使用绝对路径 '/' 确保 chunk 从服务器根路径加载；
    // 生产环境使用相对路径 './' 支持子路径部署
    base: mode === 'production' || mode === 'staging' ? './' : '/',
    resolve: {
      alias: {
        '@': resolve('src')
      },
      extensions: ['.mjs', '.js', '.ts', '.jsx', '.tsx', '.json', '.vue']
    },
    plugins: [
      vue(),
      // 表单设计器的 render 函数使用 JSX（<script lang="jsx"> 与 .jsx 文件）
      vueJsx(),
      nodePolyfills({
        // bpmn-moddle/xml2js 等依赖 process Buffer 等 Node 全局
        include: ['buffer', 'process', 'util', 'stream', 'events', 'string_decoder', 'ReadableStream', 'TransformStream'],
        globals: { Buffer: true, process: true, global: true }
      }),
      createSvgIconsPlugin({
        iconDirs: [resolve('src/assets/icons/svg')],
        symbolId: 'icon-[name]'
      }),
      viteCompression({
        verbose: false,
        disable: false,
        threshold: 10240,
        algorithm: 'gzip',
        ext: '.gz'
      })
    ],
    css: {
      preprocessorOptions: {
        scss: {
          api: 'legacy',
          charset: false
        }
      }
    },
    server: {
      host: '0.0.0.0',
      port: Number(env.VITE_APP_PORT) || 1027,
      open: true,
      allowedHosts: 'all',
      proxy: {
        // 与旧项目 vue.config.js 保持一致：/dev-api/xxx -> {target}{BASE_URL}/xxx
        [env.VITE_APP_BASE_API]: {
          target: env.VITE_APP_PROXY_TARGET || 'http://localhost:9901',
          changeOrigin: true,
          cookiePathRewrite: '/',
          rewrite: (p) => p.replace(new RegExp('^' + escapeRegExp(env.VITE_APP_BASE_API)), env.VITE_APP_BASE_URL || '/')
        },
        // AI 平台（Python FastAPI）：/dev-ai-api/xxx -> {target}/api/v1/xxx
        [env.VITE_APP_AI_API]: {
          target: env.VITE_APP_AI_PROXY_TARGET || 'http://127.0.0.1:8100',
          changeOrigin: true,
          rewrite: (p) => p.replace(new RegExp('^' + escapeRegExp(env.VITE_APP_AI_API)), '/api/v1')
        }
      }
    },
    build: {
      target: 'es2015',
      outDir: 'dist',
      assetsDir: 'static',
      chunkSizeWarningLimit: 1500,
      reportCompressedSize: false,
      sourcemap: false,
      rollupOptions: {
        output: {
          manualChunks: {
            'chunk-vue': ['vue', 'vue-router', 'vuex'],
            'chunk-element': ['element-plus', '@element-plus/icons-vue'],
            'chunk-bpmn': ['bpmn-js', 'diagram-js', 'bpmn-js-token-simulation', 'bpmn-js-bpmnlint', 'bpmnlint']
          }
        }
      }
    }
  }
})
