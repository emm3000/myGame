import { AnsweredCallSchema, ApiErrorSchema, CallProgressSchema } from '@mygame/contracts'
import type { CallerLineService } from '@mygame/domain'
import { afterAll, beforeAll, beforeEach, describe, expect, it } from 'vitest'
import { readRows } from '#account/infrastructure/http/accountRoutes.testSupport'
import { apiPackagePath } from '#apiPackagePath.testSupport'
import { createApp } from '#app'
import { type ComposedServer, composeServer } from '#composeServer'
import { serviceEnvironment } from '#composeServer.testSupport'
import { type SettableClock, settableClock } from '#settableClock.testSupport'
import { truncatePlayerTables } from '#truncatePlayerTables.testSupport'
import {
  type SentenceFeedbackStub,
  type StubReply,
  startSentenceFeedbackStub,
  stubToken,
} from '../../../infrastructure/ai/sentenceFeedbackStub.testSupport'
import {
  databaseUrl,
  jsonRequest,
  learnerRequests,
  runSql,
} from '../../../infrastructure/http/learnerRequests.testSupport'

const plainReply = 'Give me an hour.'

const writtenLine = {
  kind: 'answer',
  status: 200,
  body: {
    line: 'How long do you need?',
    modelId: 'openai/gpt-oss-20b',
    promptId: 'call-dana-1',
    servedModel: 'openai/gpt-oss-20b-0901',
    promptTokens: 600,
    cachedTokens: 300,
    completionTokens: 80,
  },
} satisfies StubReply

const failedLine = {
  kind: 'answer',
  status: 503,
  body: { failure: 'RateLimited' },
} satisfies StubReply

const unknownCallId = '00000000-0000-4000-9000-000000000001'

const holdPhraseCards = (): Promise<void> =>
  runSql(
    `INSERT INTO cards (player_id, word_id, state, stability, difficulty, last_review_at, last_rating, entered_at)
     SELECT players.id, word_id, 'review', 10, 5, '2026-12-27T10:00:00Z', 'good', '2026-12-01T08:00:00Z'
     FROM players, unnest(ARRAY['word-128', 'word-151', 'word-227']) AS word_id
     ON CONFLICT DO NOTHING`,
  )

const recordRepliedCalls = (count: number): Promise<void> =>
  runSql(
    `INSERT INTO calls (id, player_id, story_id, phrase_word_ids, said_word_ids, answered_at, first_reply_at, reply_count, request_count)
     SELECT gen_random_uuid(), players.id, 'the-demo-moved', ARRAY['word-1', 'word-2', 'word-3'], ARRAY[]::text[],
       '2026-12-27T08:00:00Z', '2026-12-27T09:00:00Z', 1, 1
     FROM players, generate_series(1, ${count})`,
  )

const everyStoredRow = async (): Promise<string> =>
  JSON.stringify(
    await readRows(
      `SELECT query_to_xml(format('SELECT * FROM public.%I', table_name), true, false, '')::text AS stored
       FROM information_schema.tables
       WHERE table_schema = 'public' AND table_type = 'BASE TABLE'`,
    ),
  )

type Signal = {
  readonly raised: Promise<void>
  readonly raise: () => void
}

const signal = (): Signal => {
  let raise = (): void => {}
  const raised = new Promise<void>((resolve) => {
    raise = resolve
  })
  return { raised, raise }
}

describe('POST /calls/{callId}/replies', () => {
  let stub: SentenceFeedbackStub
  let server: ComposedServer
  let clock: SettableClock
  let app: ReturnType<typeof createApp>
  let cookie: string
  let failures: Array<string>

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

  const composeApp = (callerLines: CallerLineService = server.callerLines): void => {
    const failureSink = { write: (line: string) => failures.push(line) }
    app = createApp({ ...server, clock, failureSink, callerLines })
  }

  const signUp = (email: string): Promise<string> => learnerRequests(() => app).signUp(email)

  beforeEach(async () => {
    await runSql(truncatePlayerTables)
    stub.replyWith(writtenLine)
    failures = []
    clock = settableClock('2026-12-27T12:00:00Z')
    composeApp()
    cookie = await signUp('ana@example.com')
    await holdPhraseCards()
  })

  const requestAnswer = async (): Promise<Response> =>
    app.request('/calls', { method: 'POST', headers: { cookie } })

  const answerCall = async (): Promise<string> =>
    AnsweredCallSchema.parse(await (await requestAnswer()).json()).callId

  const sendBody = async (callId: string, body: unknown, sender = cookie): Promise<Response> =>
    app.request(`/calls/${callId}/replies`, jsonRequest('POST', sender, body))

  const sendReply = (callId: string, turn: number, reply = plainReply): Promise<Response> =>
    sendBody(callId, {
      turn,
      reply,
      exchanges: Array.from({ length: turn - 1 }, () => ({ reply: plainReply, line: 'And?' })),
    })

  const refusalOf = async (response: Response): Promise<unknown> => ({
    status: response.status,
    body: ApiErrorSchema.parse(await response.json()),
  })

  const storedCounts = (): Promise<ReadonlyArray<unknown>> =>
    readRows('SELECT reply_count, request_count FROM calls')

  it("answers the caller's line, the phrases said so far and whether it is the last", async () => {
    const callId = await answerCall()

    const response = await sendReply(callId, 1, "I'll find out what's missing.")

    expect(response.status).toBe(200)
    expect(CallProgressSchema.parse(await response.json())).toEqual({
      line: 'How long do you need?',
      saidWordIds: ['word-128'],
      isLast: false,
    })
  })

  it('a phrase said stays said, and the third line is the goodbye once all three were', async () => {
    const callId = await answerCall()
    await sendReply(callId, 1, 'I found out, and it turned out to be bigger.')
    await sendReply(callId, 2, 'I can come up with a plan.')

    const third = CallProgressSchema.parse(await (await sendReply(callId, 3)).json())

    expect(third).toMatchObject({
      saidWordIds: ['word-128', 'word-151', 'word-227'],
      isLast: true,
    })
    expect(await readRows('SELECT finished_at FROM calls')).toEqual([
      { finished_at: new Date('2026-12-27T12:00:00Z') },
    ])
  })

  it('first replies sent at once count one reply and never pass the two resends', async () => {
    const callId = await answerCall()
    const askedBefore = stub.calls.length

    const responses = await Promise.all(Array.from({ length: 6 }, () => sendReply(callId, 1)))

    expect(responses.map(({ status }) => status).toSorted()).toEqual([200, 200, 200, 409, 409, 409])
    expect(await storedCounts()).toEqual([{ reply_count: 1, request_count: 3 }])
    expect(stub.calls.length - askedBefore).toBe(3)
  })

  it('two first replies at once spend the last call of the budget once', async () => {
    await recordRepliedCalls(3)
    const callId = await answerCall()

    const responses = await Promise.all([sendReply(callId, 1), sendReply(callId, 1)])

    expect(responses.map(({ status }) => status)).toEqual([200, 200])
    expect(
      await readRows('SELECT reply_count, request_count FROM calls WHERE id = $1', [callId]),
    ).toEqual([{ reply_count: 1, request_count: 2 }])
    expect((await requestAnswer()).status).toBe(429)
  })

  it('lines written at once add up their tokens', async () => {
    const callId = await answerCall()
    const everyLineAsked = signal()
    let askedCount = 0
    composeApp({
      ask: async (turn) => {
        const line = await server.callerLines.ask(turn)
        askedCount += 1
        if (askedCount === 3) {
          everyLineAsked.raise()
        }
        await everyLineAsked.raised
        return line
      },
    })

    await Promise.all([sendReply(callId, 1), sendReply(callId, 1), sendReply(callId, 1)])

    expect(await readRows('SELECT prompt_tokens, completion_tokens FROM calls')).toEqual([
      { prompt_tokens: 1_800, completion_tokens: 240 },
    ])
  })

  it('holds no lock of the player while the service writes the line', async () => {
    const callId = await answerCall()
    const asked = signal()
    const released = signal()
    composeApp({
      ask: async (turn) => {
        asked.raise()
        await released.raised
        return server.callerLines.ask(turn)
      },
    })

    const waiting = sendReply(callId, 1)
    await asked.raised
    const answeredMeanwhile = await requestAnswer()
    released.raise()

    expect(answeredMeanwhile.status).toBe(200)
    expect((await waiting).status).toBe(200)
  })

  it('a line that never came answers 503 with the resends left and the phrases said', async () => {
    const callId = await answerCall()
    stub.replyWith(failedLine)

    expect(await refusalOf(await sendReply(callId, 1, "I'll find out what's missing."))).toEqual({
      status: 503,
      body: {
        kind: 'CallUnavailable',
        params: { resendsLeft: 2, saidWordIds: ['word-128'] },
      },
    })
  })

  it('a third resend answers 409 CallOver', async () => {
    const callId = await answerCall()
    stub.replyWith(failedLine)
    await sendReply(callId, 1)
    await sendReply(callId, 1)
    await sendReply(callId, 1)

    expect(await refusalOf(await sendReply(callId, 1))).toEqual({
      status: 409,
      body: { kind: 'CallOver' },
    })
  })

  it('a call nobody answered is 404 UnknownCall', async () => {
    expect(await refusalOf(await sendReply(unknownCallId, 1))).toEqual({
      status: 404,
      body: { kind: 'UnknownCall' },
    })
  })

  it("another player's call is 404 UnknownCall", async () => {
    const callId = await answerCall()
    const bruno = await signUp('bruno@example.com')

    const refused = await sendBody(callId, { turn: 1, reply: plainReply, exchanges: [] }, bruno)

    expect(await refusalOf(refused)).toEqual({ status: 404, body: { kind: 'UnknownCall' } })
  })

  it.each([
    ['blank', 1, ' '],
    ['notLatin', 1, 'Я иду.'],
    ['outOfTurn', 2, plainReply],
  ])(
    'a refused reply answers 422 with the fault %s and stores nothing',
    async (fault, turn, reply) => {
      const callId = await answerCall()

      expect(await refusalOf(await sendReply(callId, turn, reply))).toEqual({
        status: 422,
        body: { kind: 'ReplyRefused', params: { fault } },
      })
      expect(await storedCounts()).toEqual([{ reply_count: 0, request_count: 0 }])
    },
  )

  it('a first reply past the budget answers 429 with nextAt', async () => {
    const callId = await answerCall()
    await recordRepliedCalls(4)

    expect(await refusalOf(await sendReply(callId, 1))).toEqual({
      status: 429,
      body: { kind: 'CallBudgetSpent', params: { nextAt: '2026-12-28T09:00:00.000Z' } },
    })
  })

  it('refuses a malformed body, a malformed call id and a signed-out request', async () => {
    const callId = await answerCall()
    const body = { turn: 1, reply: plainReply, exchanges: [] }

    const statuses = [
      await sendBody(callId, { turn: 1, reply: plainReply }),
      await sendBody(callId, { ...body, turn: 0 }),
      await sendBody('not-a-call', body),
      await sendBody(callId, body, ''),
    ].map(({ status }) => status)

    expect(statuses).toEqual([400, 400, 400, 401])
  })

  it.each([
    ['its line is written', writtenLine, 200],
    ['its line fails', failedLine, 503],
    ['the service answers off the schema', { ...writtenLine, body: { line: 'MARKED' } }, 503],
  ])('leaves no text of a call in a table or a log line when %s', async (_end, end, status) => {
    const callId = await answerCall()
    await sendReply(callId, 1)
    stub.replyWith(end)

    const response = await sendBody(callId, {
      turn: 2,
      reply: 'MARKED reply about Acme.',
      exchanges: [{ reply: 'MARKED earlier reply.', line: 'MARKED earlier line.' }],
    })

    expect(response.status).toBe(status)
    const stored = await everyStoredRow()
    expect(stored).toContain(callId)
    expect(stored).not.toMatch(/MARKED|How long do you need/)
    expect(failures.join('\n')).not.toMatch(/MARKED|How long do you need/)
  })
})
