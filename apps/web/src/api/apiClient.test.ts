import { afterEach, expect, it, vi } from 'vitest'
import { knownLearner, knownPlayer, knownTown } from '../auth/stubApiClient.testSupport'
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
  answeringFetch(409, { kind: 'TownNotFound', message: 'No town here.' })

  const outcome = await createApiClient('/api').startBuildingWork('farm')

  expect(outcome).toEqual({ ok: false, refusal: 'Unexpected' })
})

it('answers a refused close as unexpected when the body names no kind', async () => {
  answeringFetch(401, { error: 'unauthorized' })

  expect(await createApiClient('/api').closeReport('2026-11-10T09:00:00.000Z')).toBe('Unexpected')
})

it('answers a refused close by its kind', async () => {
  answeringFetch(404, { kind: 'TownNotFound' })

  expect(await createApiClient('/api').closeReport('2026-11-10T09:00:00.000Z')).toBe('TownNotFound')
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

it('answers a lesson start answered with a town as unexpected', async () => {
  answeringFetch(200, knownTown)

  expect(await createApiClient('/api').startLesson('lesson-1')).toEqual({
    ok: false,
    refusal: 'Unexpected',
  })
})

it('posts the town name to the town route', async () => {
  const fetch = answeringFetch(200, knownTown)

  const outcome = await createApiClient('/api').foundTown('Cedar Creek')

  expect(outcome).toEqual({ ok: true, value: knownTown })
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/town')
  expect(init?.method).toBe('POST')
  expect(JSON.parse(String(init?.body))).toEqual({ name: 'Cedar Creek' })
})

it('posts the place to the building work route of the town', async () => {
  const fetch = answeringFetch(200, knownTown)

  await createApiClient('/api').startBuildingWork('powerStation')

  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/town/work')
  expect(init?.method).toBe('POST')
  expect(JSON.parse(String(init?.body))).toEqual({ building: 'powerStation' })
})

it('deletes the stopped work by its place and level', async () => {
  const fetch = answeringFetch(200, knownTown)

  await createApiClient('/api').stopBuildingWork({ building: 'homes', level: 2 })

  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/town/work/homes/2')
  expect(init?.method).toBe('DELETE')
})

it('posts the hiring order to the town hiring', async () => {
  const fetch = answeringFetch(200, knownTown)

  await createApiClient('/api').placeHiringOrder({ hire: 'truck', count: 3 })

  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/town/hiring')
  expect(init?.method).toBe('POST')
  expect(JSON.parse(String(init?.body))).toEqual({ hire: 'truck', count: 3 })
})

it('deletes the stopped hiring order by its kind and start', async () => {
  const fetch = answeringFetch(200, knownTown)

  await createApiClient('/api').stopHiringOrder({
    hire: 'worker',
    startedAt: '2026-11-10T09:00:00.000Z',
  })

  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/town/hiring/worker/2026-11-10T09%3A00%3A00.000Z')
  expect(init?.method).toBe('DELETE')
})

const areaThree = {
  region: 1,
  area: 3,
  lastArea: 4,
  terrain: 'hills',
  sites: [
    { site: 1, town: null, waste: null },
    { site: 2, town: { name: 'Cedar Creek', isOwn: false }, waste: null },
  ],
}

it("reads the map of the town's own area", async () => {
  const fetch = answeringFetch(200, areaThree)

  const outcome = await createApiClient('/api').regionMap()

  expect(outcome).toEqual({ ok: true, value: areaThree })
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/town/map')
  expect(init?.method).toBe('GET')
})

it('reads the map of an area by its number', async () => {
  const fetch = answeringFetch(200, areaThree)

  await createApiClient('/api').regionMap(3)

  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/town/map/3')
  expect(init?.method).toBe('GET')
})

it('answers an area past the last one by its refusal', async () => {
  answeringFetch(404, { kind: 'AreaNotFound' })

  const outcome = await createApiClient('/api').regionMap(9)

  expect(outcome).toEqual({
    ok: false,
    refusal: 'AreaNotFound',
    error: { kind: 'AreaNotFound' },
  })
})

it('posts the job to the town jobs', async () => {
  const fetch = answeringFetch(200, knownTown)
  const job = { site: { area: 3, site: 1 }, team: { worker: 2, truck: 1 }, hours: 4 }

  const outcome = await createApiClient('/api').sendJob(job)

  expect(outcome).toEqual({ ok: true, value: knownTown })
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/town/jobs')
  expect(init?.method).toBe('POST')
  expect(JSON.parse(String(init?.body))).toEqual(job)
})

it('posts the job to the town jobs quote and answers its pay', async () => {
  const quote = { pay: { money: 0, food: 12, power: 0, material: 12 } }
  const fetch = answeringFetch(200, quote)
  const job = { site: { area: 3, site: 1 }, team: { worker: 2, truck: 1 }, hours: 4 }

  const outcome = await createApiClient('/api').quoteJob(job)

  expect(outcome).toEqual({ ok: true, value: quote })
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/town/jobs/quote')
  expect(init?.method).toBe('POST')
  expect(JSON.parse(String(init?.body))).toEqual(job)
})

it('posts the clean-up to the town clean-ups', async () => {
  const fetch = answeringFetch(200, knownTown)
  const cleanUp = { site: { area: 3, site: 4 }, team: { worker: 6, truck: 0 } }

  const outcome = await createApiClient('/api').sendCleanUp(cleanUp)

  expect(outcome).toEqual({ ok: true, value: knownTown })
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/town/clean-ups')
  expect(init?.method).toBe('POST')
  expect(JSON.parse(String(init?.body))).toEqual(cleanUp)
})

it('posts the clean-up to the clean-ups quote and answers its strength, waste, pay and cover', async () => {
  const quote = {
    strength: 6,
    waste: 9,
    pay: { money: 0, food: 0, power: 0, material: 0 },
    covers: false,
  }
  const fetch = answeringFetch(200, quote)
  const cleanUp = { site: { area: 3, site: 4 }, team: { worker: 6, truck: 0 } }

  const outcome = await createApiClient('/api').quoteCleanUp(cleanUp)

  expect(outcome).toEqual({ ok: true, value: quote })
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/town/clean-ups/quote')
  expect(init?.method).toBe('POST')
  expect(JSON.parse(String(init?.body))).toEqual(cleanUp)
})

it('calls the job back by the instant it was sent', async () => {
  const fetch = answeringFetch(200, knownTown)

  const outcome = await createApiClient('/api').callJobBack({
    sentAt: '2026-11-10T09:00:00.000Z',
  })

  expect(outcome).toEqual({ ok: true, value: knownTown })
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/town/jobs/2026-11-10T09%3A00%3A00.000Z/call-back')
  expect(init?.method).toBe('POST')
})

it('answers a town refusal with its params', async () => {
  answeringFetch(409, { kind: 'WaitingListFull', params: { cap: 2 } })

  const outcome = await createApiClient('/api').startBuildingWork('farm')

  expect(outcome).toEqual({
    ok: false,
    refusal: 'WaitingListFull',
    error: { kind: 'WaitingListFull', params: { cap: 2 } },
  })
})

const reportWithNews = {
  nextDueAt: null,
  readAt: knownTown.readAt,
  dueCount: 0,
  due: [],
  readFirst: [],
  news: [
    {
      kind: 'buildingWorkFinished',
      params: { building: 'homes', level: 2 },
      occurredAt: '2026-11-10T08:50:00.000Z',
    },
  ],
}

it('reads the Report through its schema', async () => {
  const fetch = answeringFetch(200, reportWithNews)

  const outcome = await createApiClient('/api').report()

  expect(outcome).toEqual({ ok: true, value: reportWithNews })
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/report')
  expect(init?.method).toBe('GET')
})

it('reads a Report the schema refuses as unexpected', async () => {
  answeringFetch(200, { ...reportWithNews, dueCount: -1 })

  expect(await createApiClient('/api').report()).toEqual({ ok: false, refusal: 'Unexpected' })
})

it("reads the town's news through its schema", async () => {
  const news = { items: reportWithNews.news }
  const fetch = answeringFetch(200, news)

  const outcome = await createApiClient('/api').townNews()

  expect(outcome).toEqual({ ok: true, value: news })
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/town/news')
  expect(init?.method).toBe('GET')
})

it('reads Town News the schema refuses as unexpected', async () => {
  answeringFetch(200, { items: [{ kind: 'townFounded' }] })

  expect(await createApiClient('/api').townNews()).toEqual({ ok: false, refusal: 'Unexpected' })
})

it('reads the news of a player with no town as its refusal', async () => {
  answeringFetch(404, { kind: 'TownNotFound' })

  expect(await createApiClient('/api').townNews()).toMatchObject({
    ok: false,
    refusal: 'TownNotFound',
  })
})

it('posts the close of the Report up to the readAt it is given', async () => {
  const fetch = vi.fn(
    async (_url: string, _init: RequestInit) => new Response(null, { status: 204 }),
  )
  vi.stubGlobal('fetch', fetch)

  expect(await createApiClient('/api').closeReport('2026-11-10T09:00:00.000Z')).toBeUndefined()
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/report/close?readAt=2026-11-10T09%3A00%3A00.000Z')
  expect(init?.method).toBe('POST')
})

it('posts a tip seen under its kind', async () => {
  const fetch = vi.fn(
    async (_url: string, _init: RequestInit) => new Response(null, { status: 204 }),
  )
  vi.stubGlobal('fetch', fetch)

  expect(await createApiClient('/api').markTipSeen('waitingList')).toBeUndefined()
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/town/tips/waitingList')
  expect(init?.method).toBe('POST')
})

it('posts the dismissal of the guidance', async () => {
  const fetch = vi.fn(
    async (_url: string, _init: RequestInit) => new Response(null, { status: 204 }),
  )
  vi.stubGlobal('fetch', fetch)

  expect(await createApiClient('/api').dismissGuidance()).toBeUndefined()
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/town/guidance/dismissal')
  expect(init?.method).toBe('POST')
})

it('answers a dismissal the api cannot be reached for as unexpected', async () => {
  vi.stubGlobal(
    'fetch',
    vi.fn(async () => {
      throw new TypeError('Failed to fetch')
    }),
  )

  expect(await createApiClient('/api').dismissGuidance()).toBe('Unexpected')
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
  expect(url).toBe('/api/town/texts/text-1')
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
  expect(url).toBe('/api/town/frames')
  expect(init?.method).toBe('GET')
})

it('answers frames of another shape as unexpected', async () => {
  answeringFetch(200, { words: [{ wordId: 'river', frames: [] }] })

  expect(await createApiClient('/api').keepGoingFrames()).toEqual({
    ok: false,
    refusal: 'Unexpected',
  })
})

it('answers an empty not found on a text as a text not open', async () => {
  vi.stubGlobal(
    'fetch',
    vi.fn(async () => new Response(null, { status: 404 })),
  )

  const outcome = await createApiClient('/api').text('text-9')

  expect(outcome).toEqual({ ok: true, value: { kind: 'notOpen' } })
})

it('answers a text read without a town by its refusal', async () => {
  answeringFetch(404, { kind: 'TownNotFound' })

  expect(await createApiClient('/api').text('text-1')).toMatchObject({
    ok: false,
    refusal: 'TownNotFound',
  })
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

const askingCheck = {
  checks: [
    {
      kind: 'asking',
      band: 1,
      week: 8,
      items: [
        { wordId: 'word-house', word: 'house', choices: [{ choiceId: 'c-1', gloss: 'casa' }] },
      ],
    },
  ],
}

it("reads the player's due holdout checks", async () => {
  const fetch = answeringFetch(200, { checks: [{ kind: 'due', band: 1, week: 8 }] })

  const outcome = await createApiClient('/api').holdoutChecks()

  expect(outcome).toEqual({ ok: true, value: { checks: [{ kind: 'due', band: 1, week: 8 }] } })
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/holdout-checks')
  expect(init?.method).toBe('GET')
})

it('begins a holdout check on its band and week and answers the checks it is changed to', async () => {
  const fetch = answeringFetch(200, askingCheck)

  const change = await createApiClient('/api').beginHoldoutCheck({ band: 1, week: 8 })

  expect(change).toEqual({ kind: 'changed', checks: askingCheck })
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/holdout-checks/1/8')
  expect(init?.method).toBe('POST')
})

it('skips a holdout check on its band and week', async () => {
  const fetch = answeringFetch(200, { checks: [] })

  const change = await createApiClient('/api').skipHoldoutCheck({ band: 2, week: 24 })

  expect(change).toEqual({ kind: 'changed', checks: { checks: [] } })
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/holdout-checks/2/24/skip')
  expect(init?.method).toBe('POST')
})

it('sends every answer of a holdout check at once', async () => {
  const fetch = answeringFetch(200, { checks: [] })
  const answers = { answers: [{ wordId: 'word-house', choiceId: 'c-1' }] }

  const change = await createApiClient('/api').answerHoldoutCheck({ band: 1, week: 8 }, answers)

  expect(change).toEqual({ kind: 'changed', checks: { checks: [] } })
  const [url, init] = fetch.mock.calls[0] ?? []
  expect(url).toBe('/api/holdout-checks/1/8/answers')
  expect(init?.method).toBe('POST')
  expect(JSON.parse(String(init?.body))).toEqual(answers)
})

it('answers a holdout check refused with a conflict as not open', async () => {
  vi.stubGlobal('fetch', async () => new Response(null, { status: 409 }))

  const change = await createApiClient('/api').beginHoldoutCheck({ band: 1, week: 8 })

  expect(change).toEqual({ kind: 'refused', refusal: 'notOpen' })
})

it('answers holdout check answers refused as a bad request as invalid', async () => {
  vi.stubGlobal('fetch', async () => new Response(null, { status: 400 }))

  const change = await createApiClient('/api').answerHoldoutCheck(
    { band: 1, week: 8 },
    { answers: [] },
  )

  expect(change).toEqual({ kind: 'refused', refusal: 'invalidRequest' })
})

it('answers a holdout check change the server never answered as unreachable', async () => {
  vi.stubGlobal('fetch', async () => Promise.reject(new TypeError('offline')))

  const change = await createApiClient('/api').skipHoldoutCheck({ band: 1, week: 8 })

  expect(change).toEqual({ kind: 'unreachable' })
})

it('answers a holdout check change with a body it cannot read as unreachable', async () => {
  answeringFetch(500, { kind: 'Unexpected' })

  const change = await createApiClient('/api').skipHoldoutCheck({ band: 1, week: 8 })

  expect(change).toEqual({ kind: 'unreachable' })
})
