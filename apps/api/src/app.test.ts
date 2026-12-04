import { HealthResponseSchema } from '@mygame/contracts'
import { afterAll, beforeAll, describe, expect, it } from 'vitest'
import { apiPackagePath } from './apiPackagePath.testSupport'
import { createApp } from './app'
import { type ComposedServer, composeServer } from './composeServer'
import { serviceEnvironment } from './composeServer.testSupport'

const contentDirectory = apiPackagePath('content/')

const unusedDatabaseUrl = 'postgres://composer@localhost:5432/unused'

describe('app', () => {
  let server: ComposedServer

  beforeAll(() => {
    server = composeServer(
      { DATABASE_URL: unusedDatabaseUrl, ...serviceEnvironment },
      contentDirectory,
    )
  })

  afterAll(async () => {
    await server.close()
  })

  it('answers the health route with a body the contract parses', async () => {
    const response = await createApp(server).request('/health')

    expect(response.status).toBe(200)
    expect(HealthResponseSchema.safeParse(await response.json()).success).toBe(true)
  })
})
