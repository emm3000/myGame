import type { RouteSittings, ScriptedRequest } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'
const instant = '2026-12-09T08:00:00Z'

const seedAna: ReadonlyArray<string> = [
  `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'Ana@example.com', 'x', '2026-12-01T08:00:00Z', 'es')`,
  `INSERT INTO sessions (token_digest, player_id, expires_at) VALUES (encode(sha256('live-session'), 'hex'), '${ana}', '2026-12-10T08:00:00Z')`,
]

const enterCard = (wordId: string): string =>
  `INSERT INTO cards (player_id, word_id, state, step, entered_at) VALUES ('${ana}', '${wordId}', 'learning', 0, '2026-12-02T08:00:00Z')`

type Rating = 'again' | 'good'

type ReviewedCard = {
  readonly state: 'relearning' | 'review'
  readonly step: number | null
  readonly stability: number
  readonly lastReviewAt: string
  readonly lastRating: Rating
  readonly retainedAt: string | null
}

const holdCard = (
  wordId: string,
  { state, step, stability, lastReviewAt, lastRating, retainedAt }: ReviewedCard,
): string =>
  `INSERT INTO cards (player_id, word_id, state, step, stability, difficulty, last_review_at, last_rating, entered_at, retained_at) VALUES ('${ana}', '${wordId}', '${state}', ${step}, ${stability}, 5, '${lastReviewAt}', '${lastRating}', '2026-10-01T08:00:00Z', ${retainedAt === null ? 'NULL' : `'${retainedAt}'`})`

const inReviewSince = (lastReviewAt: string, stability: number): ReviewedCard => ({
  state: 'review',
  step: null,
  stability,
  lastReviewAt,
  lastRating: 'good',
  retainedAt: null,
})

const retainedAt = (lastReviewAt: string): ReviewedCard => ({
  ...inReviewSince(lastReviewAt, 40),
  retainedAt: lastReviewAt,
})

const missedAndWaiting: ReviewedCard = {
  state: 'relearning',
  step: 0,
  stability: 1.5,
  lastReviewAt: '2026-12-09T07:55:00Z',
  lastRating: 'again',
  retainedAt: null,
}

const logReviews = (wordId: string, ratings: ReadonlyArray<Rating>): ReadonlyArray<string> =>
  ratings.map(
    (rating, day) =>
      `INSERT INTO review_log (player_id, word_id, reviewed_at, format, answer, hint_shown, rating, before_state, before_step, before_entered_at, after_state, after_step, after_stability, after_difficulty, after_last_review_at, after_last_rating, after_entered_at) VALUES ('${ana}', '${wordId}', '2026-11-1${day}T08:00:00Z', 'recognition', 'x', false, '${rating}', 'learning', 0, '2026-10-01T08:00:00Z', 'learning', 1, 2.5, 5, '2026-11-1${day}T08:00:00Z', '${rating}', '2026-10-01T08:00:00Z')`,
  )

const holdWordsOfEveryStanding: ReadonlyArray<string> = [
  holdCard('lesson-1-1', retainedAt('2026-12-05T08:00:00Z')),
  holdCard('lesson-2-1', retainedAt('2026-12-07T08:00:00Z')),
  holdCard('word-38', retainedAt('2026-12-06T08:00:00Z')),
  holdCard('word-32', inReviewSince('2026-12-08T08:00:00Z', 8)),
  holdCard('word-60', inReviewSince('2026-12-08T08:00:00Z', 3)),
  ...logReviews('word-60', ['good', 'again', 'again', 'good']),
  holdCard('word-53', missedAndWaiting),
  ...logReviews('word-53', ['again', 'good', 'again', 'good', 'again', 'good', 'again']),
  holdCard('word-48', inReviewSince('2026-12-08T09:00:00Z', 1)),
  ...logReviews('word-48', ['again', 'again', 'good']),
  holdCard('word-61', inReviewSince('2026-12-01T08:00:00Z', 8)),
  holdCard('word-62', retainedAt('2026-10-30T08:00:00Z')),
  enterCard('word-63'),
  holdCard('word-64', inReviewSince('2026-12-08T08:00:00Z', 3)),
  ...logReviews('word-64', ['again', 'good']),
  enterCard('word-1'),
]

const liveCookie = { cookie: 'session=live-session' }
const liveBearer = { authorization: 'Bearer live-session' }
const unknownCookie = { cookie: 'session=no-such-session' }

const askWords = (
  method: 'GET' | 'HEAD',
  headers: ScriptedRequest['headers'],
): ScriptedRequest => ({ method, path: '/words', headers })

const chooseNone: ScriptedRequest = {
  method: 'PUT',
  path: '/player/scaffold',
  headers: { 'content-type': 'application/json', ...liveBearer },
  body: '{"scaffold":"none"}',
}

export const getWords: RouteSittings = [
  {
    instant,
    seeds: seedAna,
    exchanges: [
      askWords('GET', {}),
      askWords('HEAD', {}),
      askWords('GET', unknownCookie),
      askWords('GET', liveCookie),
      askWords('GET', liveBearer),
      askWords('HEAD', liveBearer),
      { ...askWords('GET', liveBearer), path: '/words/' },
    ],
  },
  {
    instant,
    seeds: [...seedAna, ...holdWordsOfEveryStanding],
    exchanges: [
      askWords('GET', liveBearer),
      askWords('HEAD', liveBearer),
      chooseNone,
      askWords('GET', liveBearer),
    ],
  },
]
