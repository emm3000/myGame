import { LearnerOverviewSchema } from '@mygame/contracts'
import { afterAll, afterEach, beforeAll, beforeEach, describe, expect, it, vi } from 'vitest'
import { createApp } from '#app'
import type { ComposedServer } from '#composeServer'
import {
  learnerOf,
  type MovableClock,
  movableClock,
  runSql,
  type TownApp,
  townRequests,
  townServer,
  withCopiesOfFirstText,
} from '#town/infrastructure/http/townRoutes.testSupport'
import { truncatePlayerTables } from '#truncatePlayerTables.testSupport'
import { textReading } from './textStage.testSupport'

describe('the open texts', () => {
  let server: ComposedServer
  let clock: MovableClock
  let app: TownApp

  beforeAll(() => {
    server = townServer()
  })

  afterAll(async () => {
    await server.close()
  })

  beforeEach(async () => {
    await runSql(truncatePlayerTables)
    clock = movableClock()
    app = createApp({ ...server, clock })
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  const { signUpWithTown, readLearner } = townRequests(() => app)

  const { wordIdsUpTo, holdCards, setStability, readText, textOf, supportOf } = textReading(
    () => server,
    () => app,
  )

  it('lists each open text by its id and its title', async () => {
    const cookie = await signUpWithTown('ana@example.com')
    await holdCards('ana@example.com', wordIdsUpTo('lesson-31'), 3)

    const learner = await learnerOf(await readLearner(cookie))

    expect(learner.texts).toEqual([{ id: 'text-1', title: 'A New Course' }])
  })

  it('carries no sentence of 130 open texts on a learner read', async () => {
    const cookie = await signUpWithTown('ana@example.com')
    await holdCards('ana@example.com', wordIdsUpTo('lesson-31'), 3)
    const reading = createApp({
      ...server,
      clock,
      lessons: withCopiesOfFirstText(server.lessons, 130),
    })

    const response = await reading.request('/learner', { headers: { cookie } })
    const body = await response.text()

    expect(LearnerOverviewSchema.parse(JSON.parse(body)).texts).toHaveLength(130)
    expect(body).not.toContain('sentences')
  })

  it('serves a text with each card word’s support', async () => {
    const cookie = await signUpWithTown('ana@example.com')
    await holdCards('ana@example.com', wordIdsUpTo('lesson-31'), 3)
    await setStability('word-38', 7)
    await setStability('word-22', 30)

    const text = await textOf(await readText(cookie, 'text-1'))

    expect({ id: text.id, title: text.title }).toEqual({ id: 'text-1', title: 'A New Course' })
    expect([supportOf(text, 'course'), supportOf(text, 'river'), supportOf(text, 'news')]).toEqual([
      { shown: 'beside', text: 'curso', language: 'es' },
      { shown: 'onTap', text: 'río', language: 'es' },
      {
        shown: 'onTap',
        text: 'new information about people, places and the world',
        language: 'en',
      },
    ])
  })

  it('serves no text before the stage reaches lesson 31', async () => {
    const cookie = await signUpWithTown('ana@example.com')
    await holdCards('ana@example.com', wordIdsUpTo('lesson-30'), 3)

    const learner = await learnerOf(await readLearner(cookie))

    expect(learner.texts).toEqual([])
  })

  it('answers an empty 404 to a text the stage has not reached', async () => {
    const cookie = await signUpWithTown('ana@example.com')
    await holdCards('ana@example.com', wordIdsUpTo('lesson-30'), 3)

    const response = await readText(cookie, 'text-1')

    expect([response.status, await response.text()]).toEqual([404, ''])
  })

  it('answers an empty 404 to a text the content lacks', async () => {
    const cookie = await signUpWithTown('ana@example.com')
    await holdCards('ana@example.com', wordIdsUpTo('lesson-31'), 3)

    const response = await readText(cookie, 'text-0')

    expect([response.status, await response.text()]).toEqual([404, ''])
  })
})
