import { defineConfig } from '@playwright/test'

// Needs the Firebase emulators: run with "npm run e2e"
export default defineConfig({
  testDir: 'e2e',
  workers: 1, // The tests share one local database
  forbidOnly: Boolean(process.env.CI),
  timeout: 15_000,
  use: { baseURL: 'http://127.0.0.1:4173', locale: 'pt-BR', timezoneId: 'America/Sao_Paulo', trace: 'retain-on-failure' },
  // E2E_BROWSER=firefox or webkit (Safari) for the others; the pull requests run the three
  projects: [{ name: process.env.E2E_BROWSER ?? 'chromium', use: { browserName: (process.env.E2E_BROWSER ?? 'chromium') as 'chromium' } }],
  webServer: { command: 'vite build && vite preview --host 127.0.0.1 --port 4173 --strictPort', port: 4173 },
})
