import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import path from 'path'

// https://vite.dev/config/
export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': path.resolve(__dirname, 'src'),
    },
  },
  server: {
    // https: {
    //   // 引入证书文件
    //   key: fs.readFileSync(path.resolve(__dirname, 'localhost+3-key.pem')),
    //   cert: fs.readFileSync(path.resolve(__dirname, 'localhost+3.pem'))
    // },
    host: '0.0.0.0',
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, ''),
      },
      '/ws': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        ws: true,
      },
      '/auth': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/review': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/dm': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/face2face': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/script': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/clue': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/file': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/game': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/ai': {
        target: 'http://localhost:8080',  // ✅ 保持 localhost，可通过环境变量覆盖
        changeOrigin: true,
      },
      '/tts': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/user': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/roomScript': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      // '/ws': {
      //   target: 'ws://localhost:8080',
      //   changeOrigin: true,
      //   ws: true,
      // },
      '/chat': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      // '/admin': {
      //   target: 'http://localhost:8080',  // ← 确保指向后端地址
      //   changeOrigin: true,
      // },
      '/AiScript': {
        target: 'http://localhost:8080',  // ← 确保指向后端地址
        changeOrigin: true,
      },
      // '/community': {
      //   target: 'http://localhost:8080',
      //   changeOrigin: true,
      // },
    },
  },
})