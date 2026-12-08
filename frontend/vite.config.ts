import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  // During development, API calls go to Spring Boot, so cookies work without CORS.
  server: { proxy: { '/api': 'http://127.0.0.1:8080' } },
  // The built site goes where Spring Boot serves files from, so the release is still one app.
  build: { outDir: '../src/main/resources/static', emptyOutDir: true },
})
