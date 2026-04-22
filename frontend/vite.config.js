import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

function manualChunks(id) {
  if (!id.includes('node_modules')) {
    return
  }

  if (
    id.includes('element-plus') ||
    id.includes('@element-plus') ||
    id.includes('@floating-ui') ||
    id.includes('@ctrl/tinycolor') ||
    id.includes('async-validator') ||
    id.includes('dayjs')
  ) {
    return 'ui-vendor'
  }

  if (id.includes('marked') || id.includes('dompurify')) {
    return 'markdown-vendor'
  }

  if (id.includes('pdfjs-dist')) {
    return 'pdf-vendor'
  }

  if (id.includes('/vue/') || id.includes('\\vue\\') || id.includes('@vue')) {
    return 'vue-vendor'
  }
}

export default defineConfig({
  plugins: [vue()],
  build: {
    chunkSizeWarningLimit: 500,
    rollupOptions: {
      output: {
        manualChunks,
      },
    },
  },
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true,
      },
      '/ws': {
        target: 'ws://127.0.0.1:8080',
        changeOrigin: true,
        ws: true,
      },
    },
  },
})
