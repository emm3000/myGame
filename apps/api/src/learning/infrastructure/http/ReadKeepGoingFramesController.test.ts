import { KeepGoingFramesSchema } from '@mygame/contracts'
import { afterAll, beforeAll, beforeEach, describe, expect, it } from 'vitest'
import { createApp } from '#app'
import type { ComposedServer } from '#composeServer'
import { truncatePlayerTables } from '#truncatePlayerTables.testSupport'
import {
  type LearnerApp,
  learnerRequests,
  learnerServer,
  movableClock,
  runSql,
} from './learnerRequests.testSupport'
import { textReading } from './textStage.testSupport'

describe('the frames read', () => {
  let server: ComposedServer
  let app: LearnerApp

  beforeAll(() => {
    server = learnerServer()
  })

  afterAll(async () => {
    await server.close()
  })

  beforeEach(async () => {
    await runSql(truncatePlayerTables)
    app = createApp({ ...server, clock: movableClock() })
  })

  const { signUp } = learnerRequests(() => app)

  const { wordIdsUpTo, holdCards } = textReading(
    () => server,
    () => app,
  )

  it('answers the frames of the words the learner holds', async () => {
    const ana = await signUp('ana@example.com')
    await holdCards('ana@example.com', wordIdsUpTo('lesson-1'), 30)

    const response = await app.request('/frames', { headers: { cookie: ana } })

    expect(response.status).toBe(200)
    const { words } = KeepGoingFramesSchema.parse(await response.json())
    expect(words.map(({ wordId }) => wordId).toSorted()).toEqual([
      'lesson-1-1',
      'lesson-1-2',
      'lesson-1-3',
      'lesson-1-4',
      'lesson-1-5',
    ])
  })
})
