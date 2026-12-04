import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// Em dev, o Vite encaminha /api e /uploads para o Spring Boot (evita problemas de CORS).
export default defineConfig({
  plugins: [vue()],
  test: { environment: 'happy-dom', globals: true },   // npm test
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080',
      '/uploads': 'http://localhost:8080'
    }
  }
})
