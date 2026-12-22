import type { RouteSittings, ScriptedRequest } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'
const instant = '2026-12-09T08:00:00Z'
const lastMillisecondOfTheDay = '2026-12-09T23:59:59.999Z'
const firstMillisecondOfTheNextDay = '2026-12-10T00:00:00Z'

const seedAna: ReadonlyArray<string> = [
  `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'Ana@example.com', 'x', '2026-12-01T08:00:00Z', 'es')`,
  `INSERT INTO sessions (token_digest, player_id, expires_at) VALUES (encode(sha256('live-session'), 'hex'), '${ana}', '2026-12-11T08:00:00Z')`,
]

const enterCard = (wordId: string): string =>
  `INSERT INTO cards (player_id, word_id, state, step, entered_at) VALUES ('${ana}', '${wordId}', 'learning', 0, '2026-12-02T08:00:00Z')`

type ReviewedCard = {
  readonly state: 'learning' | 'relearning' | 'review'
  readonly step: number | null
  readonly stability: number
  readonly lastReviewAt: string
  readonly lastRating: 'again' | 'good'
}

const holdCard = (
  wordId: string,
  { state, step, stability, lastReviewAt, lastRating }: ReviewedCard,
): string =>
  `INSERT INTO cards (player_id, word_id, state, step, stability, difficulty, last_review_at, last_rating, entered_at) VALUES ('${ana}', '${wordId}', '${state}', ${step}, ${stability}, 5, '${lastReviewAt}', '${lastRating}', '2026-12-02T08:00:00Z')`

const inReviewSince = (lastReviewAt: string, stability: number): ReviewedCard => ({
  state: 'review',
  step: null,
  stability,
  lastReviewAt,
  lastRating: 'good',
})

const inReviewSinceYesterday = (stability: number): ReviewedCard =>
  inReviewSince('2026-12-08T08:00:00Z', stability)

const aDayFromItsReview = inReviewSince('2026-12-08T08:00:00Z', 2)
const aSecondNearerItsReview = inReviewSince('2026-12-08T07:59:59Z', 2)

const dueOnItsLearningStep: ReviewedCard = {
  state: 'learning',
  step: 1,
  stability: 2.5,
  lastReviewAt: '2026-12-09T07:45:00Z',
  lastRating: 'good',
}

const missedAndWaiting: ReviewedCard = {
  state: 'relearning',
  step: 0,
  stability: 1.5,
  lastReviewAt: '2026-12-09T07:55:00Z',
  lastRating: 'again',
}

const holdCardsOnBothSidesOfTheLine: ReadonlyArray<string> = [
  holdCard('lesson-1-1', inReviewSinceYesterday(40)),
  holdCard('lesson-2-1', aDayFromItsReview),
  holdCard('word-38', inReviewSinceYesterday(8)),
  holdCard('word-60', inReviewSinceYesterday(3)),
  holdCard('word-62', inReviewSinceYesterday(3)),
  holdCard('word-32', aSecondNearerItsReview),
  holdCard('word-53', missedAndWaiting),
  holdCard('word-48', dueOnItsLearningStep),
  enterCard('word-63'),
  holdCard('word-1', inReviewSinceYesterday(40)),
]

const holdFiveWordsFarFromTheirReview: ReadonlyArray<string> = [
  'lesson-1-1',
  'lesson-2-1',
  'word-38',
  'word-60',
  'word-62',
].map((wordId) => holdCard(wordId, inReviewSinceYesterday(30)))

const holdEveryWordTheLessonsTeach: ReadonlyArray<string> = [
  'lesson-1-1',
  'lesson-2-1',
  'word-38',
  'word-32',
  'word-60',
  'word-53',
  'word-48',
  'word-61',
  'word-62',
  'word-63',
  'word-64',
].map((wordId) => holdCard(wordId, inReviewSinceYesterday(30)))

const liveCookie = { cookie: 'session=live-session' }
const liveBearer = { authorization: 'Bearer live-session' }
const unknownCookie = { cookie: 'session=no-such-session' }

const askFrames = (
  method: 'GET' | 'HEAD',
  headers: ScriptedRequest['headers'],
): ScriptedRequest => ({ method, path: '/frames', headers })

const chooseNone: ScriptedRequest = {
  method: 'PUT',
  path: '/player/scaffold',
  headers: { 'content-type': 'application/json', ...liveBearer },
  body: '{"scaffold":"none"}',
}

export const getFrames: RouteSittings = [
  {
    instant,
    seeds: seedAna,
    exchanges: [
      askFrames('GET', {}),
      askFrames('HEAD', {}),
      askFrames('GET', unknownCookie),
      askFrames('GET', liveCookie),
      askFrames('GET', liveBearer),
      askFrames('HEAD', liveBearer),
      { ...askFrames('GET', liveBearer), path: '/frames/' },
    ],
  },
  {
    instant,
    seeds: [...seedAna, ...holdCardsOnBothSidesOfTheLine],
    exchanges: [
      askFrames('GET', liveBearer),
      askFrames('HEAD', liveBearer),
      chooseNone,
      askFrames('GET', liveBearer),
    ],
  },
  {
    instant: lastMillisecondOfTheDay,
    seeds: [...seedAna, ...holdFiveWordsFarFromTheirReview],
    exchanges: [askFrames('GET', liveBearer)],
  },
  {
    instant: firstMillisecondOfTheNextDay,
    seeds: [...seedAna, ...holdFiveWordsFarFromTheirReview],
    exchanges: [askFrames('GET', liveBearer)],
  },
  {
    instant,
    seeds: [...seedAna, ...holdEveryWordTheLessonsTeach],
    exchanges: [askFrames('GET', liveBearer)],
  },
]
