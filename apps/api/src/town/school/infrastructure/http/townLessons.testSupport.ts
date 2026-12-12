import type { TownOverview } from '@mygame/contracts'
import { afterAll, beforeAll, beforeEach, expect } from 'vitest'
import { createApp } from '#app'
import type { ComposedServer } from '#composeServer'
import { settableClock } from '#settableClock.testSupport'
import { truncatePlayerTables } from '#truncatePlayerTables.testSupport'
import {
  overviewOf,
  runSql,
  sessionCookieOf,
  townServer,
} from '../../../infrastructure/http/townRoutes.testSupport'

export type Player = {
  readonly cookie: string
}

export const wordIds = ['lesson-1-1', 'lesson-1-2', 'lesson-1-3', 'lesson-1-4', 'lesson-1-5']

type App = ReturnType<typeof createApp>

export type TownLessonsWorld = {
  readonly send: (player: Player, method: string, path: string, body?: unknown) => Promise<Response>
  readonly signUpWithATown: () => Promise<Player>
  readonly readTown: (player: Player) => Promise<TownOverview>
  readonly studyLessonOne: () => Promise<Player>
}

export function townLessonsWorld(): TownLessonsWorld {
  let server: ComposedServer
  let app: App

  beforeAll(() => {
    server = townServer()
  })

  afterAll(async () => {
    await server.close()
  })

  beforeEach(async () => {
    await runSql(truncatePlayerTables)
    app = createApp({ ...server, clock: settableClock('2026-11-10T08:00:00Z') })
  })

  const send = async (
    player: Player,
    method: string,
    path: string,
    body?: unknown,
  ): Promise<Response> =>
    await app.request(path, {
      method,
      headers: {
        cookie: player.cookie,
        ...(body === undefined ? {} : { 'content-type': 'application/json' }),
      },
      ...(body === undefined ? {} : { body: JSON.stringify(body) }),
    })

  const signUp = async (): Promise<Player> => {
    const response = await app.request('/auth/sign-up', {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({
        email: 'ana@example.com',
        password: 'hierro-y-lana',
        scaffold: 'es',
      }),
    })
    return { cookie: sessionCookieOf(response) }
  }

  const signUpWithATown = async (): Promise<Player> => {
    const player = await signUp()
    const founded = await send(player, 'POST', '/town', { name: 'Maple Falls' })
    expect(founded.status).toBe(200)
    return player
  }

  const readTown = async (player: Player): Promise<TownOverview> =>
    overviewOf(await send(player, 'GET', '/town'))

  const studyLessonOne = async (): Promise<Player> => {
    const player = await signUpWithATown()
    expect((await send(player, 'POST', '/lessons', { lessonId: 'lesson-1' })).status).toBe(200)
    return player
  }

  return {
    send,
    signUpWithATown,
    readTown,
    studyLessonOne,
  }
}
