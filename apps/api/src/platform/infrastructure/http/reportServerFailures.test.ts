import { PlayerSchema } from '@mygame/contracts'
import { type Clock, type FailureSink, Instant } from '@mygame/domain'
import { Client } from 'pg'
import { afterAll, beforeAll, beforeEach, describe, expect, it } from 'vitest'
import { apiPackagePath } from '#apiPackagePath.testSupport'
import { createApp } from '#app'
import { type ComposedServer, composeServer } from '#composeServer'
import { serviceEnvironment } from '#composeServer.testSupport'
import { truncatePlayerTables } from '#truncatePlayerTables.testSupport'

const contentDirectory = apiPackagePath('content/')

const frozenClock: Clock = {
  now: () => Instant.fromEpochMilliseconds(Date.parse('2026-11-03T08:00:00Z')),
}

function databaseUrl(): string {
  const url = process.env.DATABASE_URL
  if (!url) {
    throw new Error('DATABASE_URL is not set')
  }
  return url
}

const runSql = async (statement: string): Promise<void> => {
  const client = new Client({ connectionString: databaseUrl() })
  await client.connect()
  try {
    await client.query(statement)
  } finally {
    await client.end()
  }
}

const sessionCookieOf = (response: Response): string => {
  const [pair = ''] = (response.headers.get('set-cookie') ?? '').split(';')
  return pair
}

type CollectingSink = FailureSink & { readonly lines: ReadonlyArray<string> }

const collectingSink = (): CollectingSink => {
  const lines: Array<string> = []
  return { lines, write: (line) => lines.push(line) }
}

const anasEmail = 'ana@example.com'

const anasPassword = 'hierro-y-lana'

const brunosEmail = 'bruno@example.com'

describe('the server failure report', () => {
  let server: ComposedServer
  let sink: CollectingSink
  let app: ReturnType<typeof createApp>

  beforeAll(() => {
    server = composeServer({ DATABASE_URL: databaseUrl(), ...serviceEnvironment }, contentDirectory)
  })

  afterAll(async () => {
    await server.close()
  })

  beforeEach(async () => {
    await runSql(truncatePlayerTables)
    sink = collectingSink()
    app = createApp({ ...server, clock: frozenClock, failureSink: sink })
  })

  const signUpAna = async (): Promise<string> => {
    const response = await app.request('/auth/sign-up', {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ email: anasEmail, password: anasPassword, scaffold: 'es' }),
    })
    expect(response.status).toBe(201)
    PlayerSchema.parse(await response.json())
    return sessionCookieOf(response)
  }

  const startLessonOne = async (cookie: string): Promise<Response> =>
    app.request('/lessons', {
      method: 'POST',
      headers: { 'content-type': 'application/json', cookie },
      body: JSON.stringify({ lessonId: 'lesson-1' }),
    })

  it('writes one line naming the kind when a card stored past the last learning step answers 500', async () => {
    const ana = await signUpAna()
    expect((await startLessonOne(ana)).status).toBe(200)
    await runSql(
      "UPDATE cards SET step = 9, stability = 2.3, difficulty = 2.1, last_review_at = entered_at, last_rating = 'good'",
    )

    const response = await app.request('/reviews', { headers: { cookie: ana } })

    expect(response.status).toBe(500)
    expect(sink.lines).toEqual(['GET /reviews 500 UnknownMemoryStep'])
  })

  it('writes nothing for a conflict refusal', async () => {
    const ana = await signUpAna()
    expect((await startLessonOne(ana)).status).toBe(200)

    const response = await startLessonOne(ana)

    expect(response.status).toBe(409)
    expect(sink.lines).toEqual([])
  })

  const failingMailer: ComposedServer['mailer'] = { send: () => Promise.resolve('failed') }

  it('writes one line naming the kind for an unsent mail', async () => {
    const ana = await signUpAna()
    const failingApp = createApp({
      ...server,
      clock: frozenClock,
      mailer: failingMailer,
      failureSink: sink,
    })

    const response = await failingApp.request('/auth/verify-email/resend', {
      method: 'POST',
      headers: { 'content-type': 'application/json', cookie: ana },
      body: '{}',
    })

    expect(response.status).toBe(503)
    expect(sink.lines).toEqual(['POST /auth/verify-email/resend 503 MailNotSent'])
  })

  const unreachableLearners: ComposedServer['learners'] = {
    storedLearnerOf: () => Promise.reject(new TypeError('the learner store is unreachable')),
  }

  const readLearnerThroughUnreachableStore = async (session: string): Promise<Response> =>
    createApp({
      ...server,
      clock: frozenClock,
      learners: unreachableLearners,
      failureSink: sink,
    }).request('/learner', {
      headers: {
        cookie: session,
        authorization: `Bearer ${session.replace('session=', '')}`,
      },
    })

  it('answers a thrown error with an empty 500', async () => {
    const ana = await signUpAna()

    const response = await readLearnerThroughUnreachableStore(ana)

    expect({ status: response.status, body: await response.text() }).toEqual({
      status: 500,
      body: '',
    })
  })

  it('writes one line naming a thrown error by its class, never its message', async () => {
    const ana = await signUpAna()

    await readLearnerThroughUnreachableStore(ana)

    expect(sink.lines).toEqual(['GET /learner 500 TypeError'])
  })

  it('writes a line that omits the session token the request carried', async () => {
    const ana = await signUpAna()

    await readLearnerThroughUnreachableStore(ana)

    expect(sink.lines.join('\n')).not.toContain(ana.replace('session=', ''))
  })

  const refusingPlayerInserts = async (work: () => Promise<void>): Promise<void> => {
    await runSql(
      'ALTER TABLE players ADD CONSTRAINT players_refuse_inserts_probe CHECK (false) NOT VALID',
    )
    try {
      await work()
    } finally {
      await runSql('ALTER TABLE players DROP CONSTRAINT players_refuse_inserts_probe')
    }
  }

  const signUpBruno = async (): Promise<Response> =>
    app.request('/auth/sign-up', {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ email: brunosEmail, password: anasPassword, scaffold: 'es' }),
    })

  it('writes one line naming a failed query by its class and its Postgres code', async () => {
    await refusingPlayerInserts(async () => {
      await signUpBruno()
    })

    expect(sink.lines).toEqual(['POST /auth/sign-up 500 DrizzleQueryError 23514'])
  })

  it('writes a line that omits the email and the password hash a failed query carried', async () => {
    await refusingPlayerInserts(async () => {
      await signUpBruno()
    })

    const written = sink.lines.join('\n')
    expect([written.includes(brunosEmail), written.includes('$argon2id')]).toEqual([false, false])
  })
})
