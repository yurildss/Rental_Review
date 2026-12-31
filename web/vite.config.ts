import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'
import { androidTexts } from './androidTexts.ts'
import { locationFiles } from './locationFiles.ts'
import { pages } from './pages.ts'

export default defineConfig({
  plugins: [react(), androidTexts(), locationFiles(), pages()],
  // The privacy policy, the terms and the other pages that Google Play links to
  publicDir: '../docs',
  server: { port: 5173, strictPort: true },
  test: { include: ['src/**/*.test.ts'], setupFiles: 'src/testSetup.ts' },
})
