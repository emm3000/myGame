import { defineConfig } from 'vitest/config'

process.env.TZ = 'Europe/Madrid'

export default defineConfig({
  resolve: { tsconfigPaths: true },
  test: {
    environment: 'happy-dom',
    env: { API_URL: 'http://api.test' },
    setupFiles: ['./vitest.setup.ts', './src/testing/replaceNext.testSupport.ts'],
    unstubGlobals: true,
  },
})
