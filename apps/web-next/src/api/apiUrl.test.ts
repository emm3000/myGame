import { afterEach, expect, it, vi } from 'vitest'

afterEach(() => {
  vi.unstubAllEnvs()
})

it('stops and names API_URL when it is not set', async () => {
  vi.stubEnv('API_URL', undefined)

  await expect(import('./apiUrl')).rejects.toThrow('API_URL is not set')
})
