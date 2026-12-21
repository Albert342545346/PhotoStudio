import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
const api = 'http://127.0.0.1:8000'
export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    strictPort: true,
    proxy: Object.fromEntries(
      [
        '/auth',
        '/desk',
        '/branches',
        '/photographers',
        '/services',
        '/health',
        '/bookings',
        '/admin',
      ].map((path) => [path, api]),
    ),
  },
})
