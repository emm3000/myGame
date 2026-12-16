import { afterEach, expect, it, vi } from 'vitest'
import { knownLearner, knownPlayer } from '../auth/stubApiClient.testSupport'
import { createApiClient } from './apiClient'

afterEach(() => {
  vi.unstubAllGlobals()
})

const answeringFetch = (status: number, body: unknown) => {
  const fetch = vi.fn(async (_url: string, _init: RequestInit) => Response.json(body, { status }))
  vi.stubGlobal('fetch', fetch)
  return fetch
}

it('answers a session read the api answers with a 401 as no session', async () => {
  vi.stubGlobal('fetch', async () => new Response(null, { status: 401 }))

  expect(await createApiClient('/api').currentPlayer()).toBeUndefined()
})

it.each([
  ['a 500', async () => new Response(null, { status: 500 })],
  ['a network failure', () => Promise.reject(new TypeError('Failed to fetch'))],
  ['a 200 it cannot read', async () => new Response('<html></html>', { status: 200 })],
])('answers a session read that meets %s as unreachable', async (_, fetch) => {
  vi.stubGlobal('fetch', fetch)

  expect(await createApiClient('/api').currentPlayer()).toBe('unreachable')
})

it('answers a refusal that still carries a message as unexpected', async () => {
  answeringFetch(409, { kind: 'LessonAlreadyStudied', message: 'Already studied.' })

  const outcome = await createApiClient('/api').startLesson('lesson-1')

  expect(outcome).toEqual({ ok: false, refusal: 'Unexpected' })
})

it('answers a refused resend as unexpected when the body names no kind', async () => {
  answeringFetch(401, { error: 'unauthorized' })

  expect(await createApiClient('/api').resendVerification()).toBe('Unexpected')
})

it('answers a refused resend by its kind', async () => {
  answeringFetch(502, { kind: 'MailNotSent' })

  expect(await createApiClient('/api').resendVerification()).toBe('MailNotSent')
})

it('answers a resend the api accepts as no refusal', async () => {
  vi.stubGlobal('fetch', async () => new Response(null, { status: 204 }))

  expect(await createApiClient('/api').resendVerification()).toBeUndefined()
})

it("reads the due reviews from the player's reviews", async () => {
  const reviews = {
    due: [],
    readFirst: [],
    nextDueAt: '2026-09-22T12:09:00.000Z',
    readAt: '2026-09-22T12:00:00.000Z',
  }
  const fetch = answeringFetch(200, reviews)

  const outcome = await createApiClient('/api').reviews()

  expect(outcome).toEqual({ ok: true, value: reviews })
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/reviews')
  expect(init?.method).toBe('GET')
})

it("asks the hint of a word on the player's reviews", async () => {
  const fetch = answeringFetch(200, { words: [{ firstLetter: 's', letterCount: 6 }] })

  const outcome = await createApiClient('/api').reviewHint('lesson-1-2')

  expect(outcome).toEqual({ ok: true, value: { words: [{ firstLetter: 's', letterCount: 6 }] } })
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/reviews/lesson-1-2/hint')
  expect(init?.method).toBe('POST')
})

it("posts the answer to the player's reviews exactly as typed, spaces and case kept", async () => {
  const fetch = answeringFetch(200, { verdict: { kind: 'nearMiss' } })

  const outcome = await createApiClient('/api').answerReview({
    wordId: 'lesson-1-2',
    answer: ' Scool ',
  })

  expect(outcome).toEqual({ ok: true, value: { verdict: { kind: 'nearMiss' } } })
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/reviews/lesson-1-2/answer')
  expect(init?.method).toBe('POST')
  expect(init?.body).toBe('{"answer":" Scool "}')
})

it('posts a lesson start to the lessons route and reads the learner it answers', async () => {
  const fetch = answeringFetch(200, knownLearner)

  const outcome = await createApiClient('/api').startLesson('lesson-1')

  expect(outcome).toEqual({ ok: true, value: knownLearner })
  const [url, init] = fetch.mock.calls[0] ?? []
  expect([url, init?.method, init?.body]).toEqual([
    '/api/lessons',
    'POST',
    JSON.stringify({ lessonId: 'lesson-1' }),
  ])
})

it('answers a lesson start answered with a player as unexpected', async () => {
  answeringFetch(200, knownPlayer)

  expect(await createApiClient('/api').startLesson('lesson-1')).toEqual({
    ok: false,
    refusal: 'Unexpected',
  })
})

it('answers a refusal with its params', async () => {
  const spent = { kind: 'FeedbackBudgetSpent', params: { nextAt: '2026-11-10T09:00:00.000Z' } }
  answeringFetch(409, spent)

  const outcome = await createApiClient('/api').startLesson('lesson-1')

  expect(outcome).toEqual({
    ok: false,
    refusal: 'FeedbackBudgetSpent',
    error: spent,
  })
})

const openText = {
  id: 'text-1',
  title: 'A New Course',
  sentences: [[{ text: 'We are at school.', support: null }]],
}

it('reads an open text by its id', async () => {
  const fetch = answeringFetch(200, openText)

  const outcome = await createApiClient('/api').text('text-1')

  expect(outcome).toEqual({ ok: true, value: { kind: 'open', text: openText } })
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/texts/text-1')
  expect(init?.method).toBe('GET')
})

const keepGoingFrames = {
  words: [
    {
      wordId: 'river',
      frames: [[{ text: 'I live by the river.', support: null, isReadWord: false }]],
    },
  ],
}

it('reads the frames Read more offers', async () => {
  const fetch = answeringFetch(200, keepGoingFrames)

  const outcome = await createApiClient('/api').keepGoingFrames()

  expect(outcome).toEqual({ ok: true, value: keepGoingFrames })
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/frames')
  expect(init?.method).toBe('GET')
})

it('answers frames of another shape as unexpected', async () => {
  answeringFetch(200, { words: [{ wordId: 'river', frames: [] }] })

  expect(await createApiClient('/api').keepGoingFrames()).toEqual({
    ok: false,
    refusal: 'Unexpected',
  })
})

it('answers a learner read without a session as signed out', async () => {
  vi.stubGlobal('fetch', async () => new Response(null, { status: 401 }))

  expect(await createApiClient('/api').learner()).toEqual({ ok: false, refusal: 'SignedOut' })
})

it('answers an empty not found on a text as a text not open', async () => {
  vi.stubGlobal(
    'fetch',
    vi.fn(async () => new Response(null, { status: 404 })),
  )

  const outcome = await createApiClient('/api').text('text-9')

  expect(outcome).toEqual({ ok: true, value: { kind: 'notOpen' } })
})

it('puts a scaffold change and reads the player it stored', async () => {
  const stored = { ...knownPlayer, scaffold: 'none', scaffoldVersion: 1 }
  const fetch = answeringFetch(200, stored)

  const outcome = await createApiClient('/api').changeScaffold('none')

  expect(outcome).toEqual({ ok: true, value: stored })
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/player/scaffold')
  expect(init?.method).toBe('PUT')
  expect(JSON.parse(String(init?.body))).toEqual({ scaffold: 'none' })
})
