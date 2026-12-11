import { type LearnerOverview, LearnerOverviewSchema, ReviewsSchema } from '@mygame/contracts'
import { afterAll, beforeAll, beforeEach, describe, expect, it } from 'vitest'
import { createApp } from '#app'
import type { ComposedServer } from '#composeServer'
import {
  jsonRequest,
  movableClock,
  runSql,
  type TownApp,
  townRequests,
  townServer,
} from '#town/infrastructure/http/townRoutes.testSupport'
import { truncatePlayerTables } from '#truncatePlayerTables.testSupport'

describe('a lesson started without a town', () => {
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

  const startLesson = (cookie: string, lessonId: string): Promise<Response> =>
    Promise.resolve(app.request('/lessons', jsonRequest('POST', cookie, { lessonId })))

  const startedLearnerOf = async (cookie: string, lessonId: string): Promise<LearnerOverview> => {
    const response = await startLesson(cookie, lessonId)
    expect(response.status).toBe(200)
    return LearnerOverviewSchema.parse(await response.json())
  }

  it('answers the learner read with the lesson studied', async () => {
    const ana = await signUp('ana@example.com')

    const { lessons } = await startedLearnerOf(ana, 'lesson-1')

    expect(lessons.filter(({ isStudied }) => isStudied).map(({ id }) => id)).toEqual(['lesson-1'])
  })

  it('serves the started lesson’s cards as reviews', async () => {
    const ana = await signUp('ana@example.com')
    await startedLearnerOf(ana, 'lesson-1')

    const response = await app.request('/reviews', { headers: { cookie: ana } })

    expect(response.status).toBe(200)
    const { due } = ReviewsSchema.parse(await response.json())
    expect(due.map(({ wordId }) => wordId).sort()).toEqual([
      'lesson-1-1',
      'lesson-1-2',
      'lesson-1-3',
      'lesson-1-4',
      'lesson-1-5',
    ])
  })

  it('refuses a lesson the curriculum lacks with 404', async () => {
    const ana = await signUp('ana@example.com')

    const response = await startLesson(ana, 'lesson-999')

    expect(response.status).toBe(404)
  })

  it('refuses a lesson already studied with 409', async () => {
    const ana = await signUp('ana@example.com')
    await startedLearnerOf(ana, 'lesson-1')

    const response = await startLesson(ana, 'lesson-1')

    expect(response.status).toBe(409)
    expect(await response.json()).toMatchObject({ kind: 'LessonAlreadyStudied' })
  })
})
