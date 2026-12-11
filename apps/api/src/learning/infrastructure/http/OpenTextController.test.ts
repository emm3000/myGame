import { afterAll, beforeAll, beforeEach, describe, expect, it } from 'vitest'
import { createApp } from '#app'
import type { ComposedServer } from '#composeServer'
import {
  movableClock,
  runSql,
  type TownApp,
  townRequests,
  townServer,
} from '#town/infrastructure/http/townRoutes.testSupport'
import { truncatePlayerTables } from '#truncatePlayerTables.testSupport'
import { textReading } from './textStage.testSupport'

describe('a text read', () => {
  let server: ComposedServer
  let app: TownApp

  beforeAll(() => {
    server = townServer()
  })

  afterAll(async () => {
    await server.close()
  })

  beforeEach(async () => {
    await runSql(truncatePlayerTables)
    app = createApp({ ...server, clock: movableClock() })
  })

  const { signUp } = townRequests(() => app)

  const { wordIdsUpTo, holdCards, readText, textOf } = textReading(
    () => server,
    () => app,
  )

  it('opens a text for a learner with no town', async () => {
    const ana = await signUp('ana@example.com')
    await holdCards('ana@example.com', wordIdsUpTo('lesson-31'), 3)

    const response = await readText(ana, 'text-1')

    expect(response.status).toBe(200)
    const { id, title } = await textOf(response)
    expect({ id, title }).toEqual({ id: 'text-1', title: 'A New Course' })
  })
})
