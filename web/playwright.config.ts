import { defineConfig } from '@playwright/test'

// Needs the Firebase emulators: run with "npm run e2e"
export default defineConfig({
  testDir: 'e2e',
  workers: 1, // The tests share one local database
  forbidOnly: Boolean(process.env.CI),
  timeout: 15_000,
  use: { baseURL: 'http://127.0.0.1:4173', locale: 'pt-BR', timezoneId: 'America/Sao_Paulo', trace: 'retain-on-failure' },
  webServer: { command: 'vite build && vite preview --host 127.0.0.1 --port 4173 --strictPort', port: 4173 },
})
