/// <reference types="vitest" />
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  css: {
    // O Sass avisa sobre código do próprio Bootstrap; aqui só interessam os avisos do projeto.
    preprocessorOptions: { scss: { quietDeps: true } },
  },
  server: {
    port: 5173,
    // Em desenvolvimento, /api vai para o Spring Boot: sem CORS e sem URL fixa no código.
    proxy: {
      '/api': process.env.API_URL ?? 'http://localhost:8080',
    },
  },
  test: {
    environment: 'jsdom',
  },
})
