import { defineConfig } from 'vitest/config'

process.env.TZ = 'Europe/Madrid'

export default defineConfig({
  resolve: { tsconfigPaths: true },
  test: { environment: 'happy-dom', setupFiles: ['./vitest.setup.ts'] },
})
