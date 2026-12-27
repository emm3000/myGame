import { ApiErrorSchema } from '@mygame/contracts'
import type { SentenceFeedbackService } from '@mygame/domain'
import { Client } from 'pg'
import { afterAll, beforeAll, beforeEach, describe, expect, it } from 'vitest'
import { sessionCookieOf } from '#account/infrastructure/http/accountRoutes.testSupport'
import { apiPackagePath } from '#apiPackagePath.testSupport'
import { createApp } from '#app'
import { type ComposedServer, composeServer } from '#composeServer'
import { serviceEnvironment } from '#composeServer.testSupport'
import { type SettableClock, settableClock } from '#settableClock.testSupport'
import { truncatePlayerTables } from '#truncatePlayerTables.testSupport'
import { AiServiceClient } from '../ai/AiServiceClient'
import { HttpSentenceFeedbackService } from '../ai/HttpSentenceFeedbackService'
import {
  naturalReply,
  type SentenceFeedbackStub,
  startSentenceFeedbackStub,
  stubToken,
} from '../ai/sentenceFeedbackStub.testSupport'

type App = ReturnType<typeof createApp>

type StoredRow = {
  readonly kind: string | null
  readonly correction: string | null
  readonly model_id: string | null
  readonly prompt_id: string | null
  readonly served_model: string | null
  readonly prompt_tokens: number | null
  readonly cached_tokens: number | null
  readonly completion_tokens: number | null
  readonly failure: string | null
}

const lessonWord = 'lesson-1-1'

const databaseUrl = (): string => {
  const url = process.env.DATABASE_URL
  if (!url) {
    throw new Error('DATABASE_URL is not set')
  }
  return url
}

const withClient = async <T>(work: (client: Client) => Promise<T>): Promise<T> => {
  const client = new Client({ connectionString: databaseUrl() })
  await client.connect()
  try {
    return await work(client)
  } finally {
    await client.end()
  }
}

const storedRows = (): Promise<ReadonlyArray<StoredRow>> =>
  withClient(async (client) => {
    const rows = await client.query<StoredRow>(
      `SELECT kind, correction, model_id, prompt_id, served_model, prompt_tokens, cached_tokens,
         completion_tokens, failure
       FROM sentence_feedback_requests ORDER BY asked_at`,
    )
    return rows.rows
  })

const correctedReply = {
  kind: 'answer',
  status: 200,
  body: {
    kind: 'corrected',
    correction: 'I go to school on Mondays.',
    modelId: 'openai/gpt-oss-120b',
    promptId: 'sentence-feedback-1',
    servedModel: 'openai/gpt-oss-120b-0901',
    promptTokens: 412,
    cachedTokens: 256,
    completionTokens: 97,
  },
} as const

describe('the sentence feedback route', () => {
  let stub: SentenceFeedbackStub
  let server: ComposedServer
  let clock: SettableClock
  let app: App

  beforeAll(async () => {
    stub = await startSentenceFeedbackStub()
    server = composeServer(
      {
        DATABASE_URL: databaseUrl(),
        ...serviceEnvironment,
        AI_SERVICE_URL: stub.url,
        AI_SERVICE_TOKEN: stubToken,
      },
      apiPackagePath('content/'),
    )
  })

  afterAll(async () => {
    await server.close()
    await stub.close()
  })

  beforeEach(async () => {
    await withClient((client) => client.query(truncatePlayerTables))
    stub.replyWith(naturalReply)
    clock = settableClock('2026-12-04T12:00:00Z')
    app = createApp({ ...server, clock })
  })

  const appAsking = (sentenceFeedback: SentenceFeedbackService): void => {
    app = createApp({ ...server, clock, sentenceFeedback })
  }

  const signUp = async (email = 'ana@example.com'): Promise<string> => {
    const response = await app.request('/auth/sign-up', {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ email, password: 'hierro-y-lana', scaffold: 'es' }),
    })
    return sessionCookieOf(response)
  }

  const ask = async (cookie: string, sentence: string, wordId = lessonWord): Promise<Response> =>
    await app.request('/sentence-feedback', {
      method: 'POST',
      headers: { cookie, 'content-type': 'application/json' },
      body: JSON.stringify({ wordId, sentence }),
    })

  const refusalOf = async (
    response: Response,
  ): Promise<{ readonly status: number; readonly body: unknown }> => ({
    status: response.status,
    body: ApiErrorSchema.parse(await response.json()),
  })

  it('answers a sentence the service corrected with its kind alone', async () => {
    stub.replyWith(correctedReply)
    const player = await signUp()

    const response = await ask(player, 'I go to school on Monday.')

    expect({ status: response.status, body: await response.json() }).toEqual({
      status: 200,
      body: { kind: 'corrected' },
    })
  })

  it('answers a sentence a stored row corrected with its kind alone', async () => {
    stub.replyWith(correctedReply)
    const player = await signUp()
    await ask(player, 'I go to school on Monday.')
    stub.replyWith(naturalReply)

    const response = await ask(player, 'i go to school on monday .')

    expect({ status: response.status, body: await response.json() }).toEqual({
      status: 200,
      body: { kind: 'corrected' },
    })
  })

  it('stores the model asked, the prompt, the model served and the three token counts', async () => {
    stub.replyWith(correctedReply)
    const player = await signUp()

    await ask(player, 'I go to school on Monday.')

    expect(await storedRows()).toEqual([
      {
        kind: 'corrected',
        correction: 'I go to school on Mondays.',
        model_id: 'openai/gpt-oss-120b',
        prompt_id: 'sentence-feedback-1',
        served_model: 'openai/gpt-oss-120b-0901',
        prompt_tokens: 412,
        cached_tokens: 256,
        completion_tokens: 97,
        failure: null,
      },
    ])
  })

  it('sends the service the token as a bearer and a body of the sentence alone', async () => {
    const player = await signUp()
    const before = stub.calls.length

    await ask(player, 'I go to school on Monday.')

    expect(stub.calls.slice(before)).toEqual([
      {
        method: 'POST',
        path: '/sentence-feedback',
        authorization: `Bearer ${stubToken}`,
        body: { sentence: 'I go to school on Monday.' },
      },
    ])
  })

  it('answers a sentence that reads as a stored one without asking the service', async () => {
    const player = await signUp()
    await ask(player, 'I go to school on Monday.')
    const before = stub.calls.length

    const response = await ask(player, 'i go to school on monday .')

    expect(response.status).toBe(200)
    expect(stub.calls.length).toBe(before)
  })

  it('refuses with 503 when the service answers 503', async () => {
    stub.replyWith({ kind: 'answer', status: 503, body: { failure: 'KeyMissing' } })
    const player = await signUp()

    expect(await refusalOf(await ask(player, 'I go to school.'))).toEqual({
      status: 503,
      body: { kind: 'SentenceFeedbackUnavailable' },
    })
  })

  it('records the failure the service named as the request end', async () => {
    stub.replyWith({ kind: 'answer', status: 503, body: { failure: 'KeyMissing' } })
    const player = await signUp()

    await ask(player, 'I go to school.')

    expect((await storedRows()).map(({ kind, failure }) => ({ kind, failure }))).toEqual([
      { kind: null, failure: 'KeyMissing' },
    ])
  })

  it('refuses with 503 when the service holds the request past the wait', async () => {
    stub.replyWith({ kind: 'hold' })
    appAsking(new HttpSentenceFeedbackService(new AiServiceClient(stub.url, stubToken, 300)))
    const player = await signUp()

    const refusal = await refusalOf(await ask(player, 'I go to school.'))

    expect({ refusal, ends: (await storedRows()).map(({ failure }) => failure) }).toEqual({
      refusal: { status: 503, body: { kind: 'SentenceFeedbackUnavailable' } },
      ends: ['TimedOut'],
    })
  })

  it('refuses with 503 when the service is unreachable', async () => {
    appAsking(
      new HttpSentenceFeedbackService(new AiServiceClient('http://127.0.0.1:1', stubToken, 2_000)),
    )
    const player = await signUp()

    const refusal = await refusalOf(await ask(player, 'I go to school.'))

    expect({ refusal, ends: (await storedRows()).map(({ failure }) => failure) }).toEqual({
      refusal: { status: 503, body: { kind: 'SentenceFeedbackUnavailable' } },
      ends: ['Unreachable'],
    })
  })

  it('refuses with 429 and the instant the next check opens once the player spent the budget', async () => {
    const player = await signUp()
    for (const index of Array.from({ length: 20 }, (_, at) => at)) {
      clock.setTo(`2026-12-04T12:${String(index).padStart(2, '0')}:00Z`)
      expect((await ask(player, `I go to school ${index} times.`)).status).toBe(200)
    }
    clock.setTo('2026-12-04T13:00:00Z')

    expect(await refusalOf(await ask(player, 'I go to school again.'))).toEqual({
      status: 429,
      body: { kind: 'FeedbackBudgetSpent', params: { nextAt: '2026-12-05T12:00:00.000Z' } },
    })
  })

  it('refuses with 422 a sentence with a letter outside the Latin script', async () => {
    const player = await signUp()

    expect(await refusalOf(await ask(player, 'Я иду в школу.'))).toEqual({
      status: 422,
      body: { kind: 'OwnSentenceRefused', params: { fault: 'notLatin' } },
    })
  })

  it('refuses with 409 a word no lesson holds', async () => {
    const player = await signUp()

    expect(await refusalOf(await ask(player, 'I go to school.', 'no-such-word'))).toEqual({
      status: 409,
      body: { kind: 'UnknownWord' },
    })
  })

  it('refuses a request with no sentence as malformed', async () => {
    const player = await signUp()

    const response = await app.request('/sentence-feedback', {
      method: 'POST',
      headers: { cookie: player, 'content-type': 'application/json' },
      body: JSON.stringify({ wordId: lessonWord }),
    })

    expect(response.status).toBe(400)
  })

  it('refuses a signed-out request', async () => {
    const response = await app.request('/sentence-feedback', {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ wordId: lessonWord, sentence: 'I go to school.' }),
    })

    expect(response.status).toBe(401)
  })
})
