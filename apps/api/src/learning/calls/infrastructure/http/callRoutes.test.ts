import { AnsweredCallSchema, ApiErrorSchema, CallOfferSchema } from '@mygame/contracts'
import { afterAll, beforeAll, beforeEach, describe, expect, it } from 'vitest'
import { readRows, sessionCookieOf } from '#account/infrastructure/http/accountRoutes.testSupport'
import { createApp } from '#app'
import type { ComposedServer } from '#composeServer'
import { type SettableClock, settableClock } from '#settableClock.testSupport'
import { truncatePlayerTables } from '#truncatePlayerTables.testSupport'
import { learnerServer, runSql } from '../../../infrastructure/http/learnerRequests.testSupport'

const findOut = { wordId: 'word-128', phrase: 'find out', meaning: 'averiguar (preguntando)' }
const comeUp = { wordId: 'word-151', phrase: 'come up', meaning: 'idear (le sigue «with»)' }
const turnOut = { wordId: 'word-227', phrase: 'turn out', meaning: 'resultar' }
const endUp = { wordId: 'word-251', phrase: 'end up', meaning: 'acabar' }

const everyPhrase = [findOut, comeUp, turnOut, endUp]

const holdCards = (
  phrases: ReadonlyArray<{ readonly wordId: string }>,
  stability = 10,
): Promise<void> =>
  runSql(
    `INSERT INTO cards (player_id, word_id, state, stability, difficulty, last_review_at, last_rating, entered_at)
     SELECT players.id, word_id, 'review', ${stability}, 5, '2026-12-27T10:00:00Z', 'good', '2026-12-01T08:00:00Z'
     FROM players, unnest(ARRAY[${phrases.map(({ wordId }) => `'${wordId}'`).join(', ')}]) AS word_id`,
  )

const recordRepliedCalls = (count: number): Promise<void> =>
  runSql(
    `INSERT INTO calls (id, player_id, story_id, phrase_word_ids, said_word_ids, answered_at, first_reply_at, reply_count, request_count)
     SELECT gen_random_uuid(), players.id, 'the-demo-moved', ARRAY['word-1', 'word-2', 'word-3'], ARRAY[]::text[],
       '2026-12-27T08:00:00Z', '2026-12-27T09:00:00Z', 1, 1
     FROM players, generate_series(1, ${count})`,
  )

const storedCalls = (): Promise<ReadonlyArray<unknown>> =>
  readRows('SELECT id, phrase_word_ids, reply_count FROM calls')

describe('the call routes', () => {
  let server: ComposedServer
  let clock: SettableClock
  let app: ReturnType<typeof createApp>
  let cookie: string

  beforeAll(() => {
    server = learnerServer()
  })

  afterAll(async () => {
    await server.close()
  })

  beforeEach(async () => {
    await runSql(truncatePlayerTables)
    clock = settableClock('2026-12-27T12:00:00Z')
    app = createApp({ ...server, clock })
    const signedUp = await app.request('/auth/sign-up', {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({
        email: 'ana@example.com',
        password: 'hierro-y-lana',
        scaffold: 'es',
      }),
    })
    cookie = sessionCookieOf(signedUp)
  })

  const readOffer = async (): Promise<Response> =>
    app.request('/calls/offer', { headers: { cookie } })

  const answerCall = async (): Promise<Response> =>
    app.request('/calls', { method: 'POST', headers: { cookie } })

  const refusalOf = async (response: Response): Promise<unknown> => ({
    status: response.status,
    body: ApiErrorSchema.parse(await response.json()),
  })

  it("the offer answers three phrases, each with its meaning for the player's scaffold, and writes nothing", async () => {
    await holdCards(everyPhrase)
    await answerCall()
    const before = await storedCalls()

    const response = await readOffer()

    expect(response.status).toBe(200)
    expect(CallOfferSchema.parse(await response.json())).toEqual({
      phrases: [findOut, comeUp, turnOut],
    })
    expect(before).toHaveLength(1)
    expect(await storedCalls()).toEqual(before)
  })

  it("Answer stores the call and returns its id, its phrases and the story's first line", async () => {
    await holdCards(everyPhrase)

    const response = await answerCall()

    expect(response.status).toBe(200)
    const answered = AnsweredCallSchema.parse(await response.json())
    expect(answered).toEqual({
      callId: answered.callId,
      phrases: [findOut, comeUp, turnOut],
      firstLine:
        "Finally! The client moved the demo to three o'clock today, and you're not at your desk. What happened?",
    })
    expect(await storedCalls()).toEqual([
      {
        id: answered.callId,
        phrase_word_ids: ['word-128', 'word-151', 'word-227'],
        reply_count: 0,
      },
    ])
  })

  it("Answer deletes the player's earlier call with no reply", async () => {
    await holdCards(everyPhrase)
    await answerCall()

    const { callId } = AnsweredCallSchema.parse(await (await answerCall()).json())

    expect(await storedCalls()).toEqual([expect.objectContaining({ id: callId })])
  })

  it('simultaneous Answers all succeed and leave one call', async () => {
    await holdCards(everyPhrase)

    const responses = await Promise.all(Array.from({ length: 6 }, () => answerCall()))

    expect(responses.map(({ status }) => status)).toEqual([200, 200, 200, 200, 200, 200])
    expect(await storedCalls()).toHaveLength(1)
  })

  it('Answer asks for another phrase when one has come near its review since the offer', async () => {
    await holdCards([findOut], 1)
    await holdCards([comeUp, turnOut, endUp])
    const offer = CallOfferSchema.parse(await (await readOffer()).json())
    clock.setTo('2026-12-28T04:00:00Z')

    const answered = AnsweredCallSchema.parse(await (await answerCall()).json())

    expect({ offered: offer.phrases, asked: answered.phrases }).toEqual({
      offered: [findOut, comeUp, turnOut],
      asked: [comeUp, turnOut, endUp],
    })
  })

  describe.each([
    ['the offer', () => readOffer()],
    ['Answer', () => answerCall()],
  ])('%s refusing', (_route, request) => {
    it('fewer than three phrases answers NotEnoughCallPhrases', async () => {
      await holdCards([findOut, comeUp])

      expect(await refusalOf(await request())).toEqual({
        status: 409,
        body: { kind: 'NotEnoughCallPhrases' },
      })
    })

    it('a spent budget answers CallBudgetSpent with nextAt', async () => {
      await holdCards(everyPhrase)
      await recordRepliedCalls(4)

      expect(await refusalOf(await request())).toEqual({
        status: 429,
        body: { kind: 'CallBudgetSpent', params: { nextAt: '2026-12-28T09:00:00.000Z' } },
      })
    })
  })
})
