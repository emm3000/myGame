import { afterAll, afterEach, beforeAll, beforeEach, describe, expect, it, vi } from 'vitest'
import { createApp } from '#app'
import type { ComposedServer } from '#composeServer'
import { truncatePlayerTables } from '#truncatePlayerTables.testSupport'
import {
  type MovableClock,
  movableClock,
  overviewOf,
  runSql,
  type TownApp,
  townRequests,
  townServer,
  withNoLessons,
} from '../../../infrastructure/http/townRoutes.testSupport'

describe('the town route', () => {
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

  const { signUpWithTown, readTown, startWork, startLesson } = townRequests(() => app)

  describe('the cards the town reads', () => {
    it('answers no next review before a card enters', async () => {
      const cookie = await signUpWithTown('ana@example.com')

      expect((await overviewOf(await readTown(cookie))).nextDueAt).toBeNull()
    })

    it('reads the town of a studied lesson that left the curriculum', async () => {
      const cookie = await signUpWithTown('ana@example.com')
      await startLesson(cookie, 'lesson-1')
      const emptied = createApp({
        ...server,
        clock,
        lessons: withNoLessons(server.lessons),
      })

      const read = await emptied.request('/town', { headers: { cookie } })

      expect((await overviewOf(read)).learning.inLearning).toBe(5)
    })
  })

  describe('the guidance', () => {
    const markTipSeen = (cookie: string, tip: string): Promise<Response> =>
      Promise.resolve(app.request(`/town/tips/${tip}`, { method: 'POST', headers: { cookie } }))

    it('answers a town with no next step', async () => {
      const cookie = await signUpWithTown('ana@example.com')

      expect(await (await readTown(cookie)).json()).not.toHaveProperty('nextStep')
    })

    it('serves no dismissal of the guidance', async () => {
      const cookie = await signUpWithTown('ana@example.com')

      const response = await app.request('/town/guidance/dismissal', {
        method: 'POST',
        headers: { cookie },
      })

      expect(response.status).toBe(404)
    })

    it('answers no tip while no concept matters', async () => {
      const cookie = await signUpWithTown('ana@example.com')

      expect((await overviewOf(await readTown(cookie))).tip).toBeNull()
    })

    it('answers the tip of a concept that matters', async () => {
      const cookie = await signUpWithTown('ana@example.com')

      const started = await overviewOf(await startWork(cookie, 'farm'))

      expect(started.tip).toBe('waitingList')
    })

    it('marks a tip seen once', async () => {
      const cookie = await signUpWithTown('ana@example.com')
      await startWork(cookie, 'farm')

      const statuses = [
        (await markTipSeen(cookie, 'waitingList')).status,
        (await markTipSeen(cookie, 'waitingList')).status,
      ]
      const read = await overviewOf(await readTown(cookie))

      expect(statuses).toEqual([204, 204])
      expect(read.tip).toBeNull()
    })

    it('answers an unknown tip with an empty 400', async () => {
      const cookie = await signUpWithTown('ana@example.com')

      const response = await markTipSeen(cookie, 'peasants')

      expect([response.status, await response.text()]).toEqual([400, ''])
    })
  })
})
