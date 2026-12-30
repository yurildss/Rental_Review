import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'
import { androidTexts } from './androidTexts.ts'

export default defineConfig({
  plugins: [react(), androidTexts()],
  // The privacy policy, the terms and the other pages that Google Play links to
  publicDir: '../docs',
  server: { port: 5173, strictPort: true },
  test: { include: ['src/**/*.test.ts'] },
})
