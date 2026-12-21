import { ok, type PasswordHasher, type Sessions, type UnitOfWork } from '@mygame/domain'
import { MemoryMailer } from '@mygame/domain/testing'
import { afterAll, beforeAll, beforeEach, describe, expect, it } from 'vitest'
import { createApp } from '#app'
import { type ComposedServer, composeServer } from '#composeServer'
import { serviceEnvironment } from '#composeServer.testSupport'
import type { ComposedStores } from '#composeStores'
import { playerLockQuery, startContender } from '#lockWaitProbe.testSupport'
import {
  anasSignIn,
  contentDirectory,
  databaseUrl,
  type MovableClock,
  movableClock,
  passwordResets,
  post,
  storedSessionKeys,
  truncateAccounts,
} from './accountRoutes.testSupport'

type RaceEnd = {
  readonly signIn: number
  readonly reset: number
  readonly openSessions: number
}

type Pause = {
  readonly reached: Promise<void>
  readonly reach: () => Promise<void>
  readonly release: () => void
}

const newPassword = 'acero-y-trigo'

const raceTimeoutMilliseconds = 30_000

const pause = (): Pause => {
  let arrive = (): void => {}
  let release = (): void => {}
  const reached = new Promise<void>((settle) => {
    arrive = settle
  })
  const released = new Promise<void>((settle) => {
    release = settle
  })
  return {
    reached,
    reach: () => {
      arrive()
      return released
    },
    release: () => release(),
  }
}

const withSessions = (
  unitOfWork: UnitOfWork<ComposedStores>,
  sessionsFrom: (sessions: Sessions) => Partial<Sessions>,
): UnitOfWork<ComposedStores> => ({
  transact: (work) =>
    unitOfWork.transact((stores) => {
      const { sessions } = stores
      return work({
        ...stores,
        sessions: {
          openSession: (session) => sessions.openSession(session),
          renewSession: (token, now, expiresAt) => sessions.renewSession(token, now, expiresAt),
          closeSession: (token) => sessions.closeSession(token),
          closeSessionsOf: (playerId) => sessions.closeSessionsOf(playerId),
          ...sessionsFrom(sessions),
        },
      })
    }),
})

const runningAfterCheck = (
  passwords: PasswordHasher,
  afterCheck: () => Promise<void>,
): PasswordHasher => ({
  hashOf: (password) => passwords.hashOf(password),
  matches: async (storedHash, password) => {
    const isMatch = await passwords.matches(storedHash, password)
    await afterCheck()
    return isMatch
  },
})

const request = async (
  app: ReturnType<typeof createApp>,
  path: string,
  body: object,
): Promise<Response> => app.request(path, post(body))

describe('a sign-in racing a password reset', () => {
  let server: ComposedServer
  let clock: MovableClock
  let mailer: MemoryMailer
  let app: ReturnType<typeof createApp>

  beforeAll(() => {
    server = composeServer({ DATABASE_URL: databaseUrl(), ...serviceEnvironment }, contentDirectory)
  })

  afterAll(async () => {
    await server.close()
  })

  beforeEach(async () => {
    await truncateAccounts()
    clock = movableClock()
    mailer = new MemoryMailer()
    app = createApp({ ...server, clock, mailer })
  })

  const { verifiedAna, resetPassword, resetLinkOfAna } = passwordResets(
    () => app,
    () => server,
    () => mailer,
  )

  const contendForThePlayer = (
    start: () => Promise<Response>,
  ): ReturnType<typeof startContender<Response>> =>
    startContender({
      openConnection: () => server.unitOfWork.transact(async () => ok(undefined)),
      start,
      lockQueries: [playerLockQuery],
    })

  const readRaceEnd = async (signIn: Response, reset: Response): Promise<RaceEnd> => ({
    signIn: signIn.status,
    reset: reset.status,
    openSessions: (await storedSessionKeys()).length,
  })

  it('refuses the old password when the reset commits after the check', async () => {
    await verifiedAna()
    const resetLink = await resetLinkOfAna()
    const resets: Array<Response> = []
    const signInApp = createApp({
      ...server,
      clock,
      mailer,
      passwords: runningAfterCheck(server.passwords, async () => {
        resets.push(await resetPassword(resetLink, newPassword))
      }),
    })

    const signIn = await request(signInApp, '/auth/sign-in', anasSignIn)

    const [reset = new Response(null, { status: 500 })] = resets
    expect(await readRaceEnd(signIn, reset)).toEqual({ signIn: 401, reset: 204, openSessions: 0 })
  })

  it(
    'refuses the old password when a reset is under way',
    async () => {
      await verifiedAna()
      const resetLink = await resetLinkOfAna()
      const beforeCommit = pause()
      const resetApp = createApp({
        ...server,
        clock,
        mailer,
        unitOfWork: withSessions(server.unitOfWork, (sessions) => ({
          closeSessionsOf: async (playerId) => {
            await sessions.closeSessionsOf(playerId)
            await beforeCommit.reach()
          },
        })),
      })

      const reset = request(resetApp, '/auth/reset-password', {
        token: resetLink,
        password: newPassword,
      })
      await beforeCommit.reached
      const { hasWaited, answer: signIn } = await contendForThePlayer(() =>
        request(app, '/auth/sign-in', anasSignIn),
      ).finally(beforeCommit.release)

      expect({ hasWaited, ...(await readRaceEnd(await signIn, await reset)) }).toEqual({
        hasWaited: true,
        signIn: 401,
        reset: 204,
        openSessions: 0,
      })
    },
    raceTimeoutMilliseconds,
  )

  it(
    'leaves no session open when a reset starts during the sign-in',
    async () => {
      await verifiedAna()
      const resetLink = await resetLinkOfAna()
      const beforeCommit = pause()
      const signInApp = createApp({
        ...server,
        clock,
        mailer,
        unitOfWork: withSessions(server.unitOfWork, (sessions) => ({
          openSession: async (session) => {
            await sessions.openSession(session)
            await beforeCommit.reach()
          },
        })),
      })

      const signIn = request(signInApp, '/auth/sign-in', anasSignIn)
      await beforeCommit.reached
      const { hasWaited, answer: reset } = await contendForThePlayer(() =>
        resetPassword(resetLink, newPassword),
      ).finally(beforeCommit.release)

      expect({ hasWaited, ...(await readRaceEnd(await signIn, await reset)) }).toEqual({
        hasWaited: true,
        signIn: 200,
        reset: 204,
        openSessions: 0,
      })
    },
    raceTimeoutMilliseconds,
  )
})
