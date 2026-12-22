import type { RouteSittings, ScriptedRequest } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'
const instant = '2026-12-09T08:00:00Z'

const seedAna: ReadonlyArray<string> = [
  `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'Ana@example.com', 'x', '2026-12-01T08:00:00Z', 'es')`,
  `INSERT INTO sessions (token_digest, player_id, expires_at) VALUES (encode(sha256('live-session'), 'hex'), '${ana}', '2026-12-10T08:00:00Z')`,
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

const eightHoursFromItsReview = inReviewSince('2026-12-08T16:00:00Z', 1)
const aSecondNearerItsReview = inReviewSince('2026-12-08T15:59:59Z', 1)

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

const holdACardOfEachState: ReadonlyArray<string> = [
  holdCard('lesson-1-1', inReviewSinceYesterday(7)),
  holdCard('lesson-2-1', eightHoursFromItsReview),
  holdCard('word-38', inReviewSinceYesterday(30)),
  holdCard('word-32', inReviewSinceYesterday(1)),
  enterCard('word-60'),
  holdCard('word-53', missedAndWaiting),
  holdCard('word-48', dueOnItsLearningStep),
  holdCard('word-62', aSecondNearerItsReview),
]

const placeOutOfBandTwo: ReadonlyArray<string> = [
  `INSERT INTO placements (player_id, kind, decided_at) VALUES ('${ana}', 'taken', '2026-12-02T08:00:00Z')`,
  `INSERT INTO placement_scores (player_id, band, score, taken_at) VALUES ('${ana}', 2, 30, '2026-12-02T08:10:00Z')`,
]

const liveCookie = { cookie: 'session=live-session' }
const liveBearer = { authorization: 'Bearer live-session' }
const unknownCookie = { cookie: 'session=no-such-session' }

const askLesson = (
  method: 'GET' | 'HEAD',
  lessonId: string,
  headers: ScriptedRequest['headers'],
): ScriptedRequest => ({ method, path: `/lessons/${lessonId}`, headers })

const chooseNone: ScriptedRequest = {
  method: 'PUT',
  path: '/player/scaffold',
  headers: { 'content-type': 'application/json', ...liveBearer },
  body: '{"scaffold":"none"}',
}

const everyLesson: ReadonlyArray<ScriptedRequest> = [
  'lesson-1',
  'lesson-2',
  'lesson-3',
  'lesson-4',
  'lesson-5',
].map((lessonId) => askLesson('GET', lessonId, liveBearer))

export const getLessonsLessonId: RouteSittings = [
  {
    instant,
    seeds: seedAna,
    exchanges: [
      askLesson('GET', 'lesson-1', {}),
      askLesson('HEAD', 'lesson-1', {}),
      askLesson('GET', 'lesson-1', unknownCookie),
      askLesson('GET', 'lesson-999', {}),
      askLesson('GET', 'lesson-1', liveCookie),
      askLesson('HEAD', 'lesson-1', liveCookie),
      askLesson('HEAD', 'lesson-1', liveBearer),
      askLesson('GET', 'lesson-999', liveCookie),
      askLesson('GET', 'lesson-999', liveBearer),
      askLesson('HEAD', 'lesson-999', liveBearer),
      askLesson('GET', 'lesson%2D1', liveBearer),
      askLesson('GET', 'lesson-1/', liveBearer),
      askLesson('GET', '', liveBearer),
      askLesson('GET', '', {}),
    ],
  },
  {
    instant,
    seeds: seedAna,
    exchanges: [...everyLesson, chooseNone, ...everyLesson],
  },
  {
    instant,
    seeds: [...seedAna, ...holdACardOfEachState],
    exchanges: [...everyLesson, askLesson('HEAD', 'lesson-3', liveBearer)],
  },
  {
    instant,
    seeds: [...seedAna, ...placeOutOfBandTwo, enterCard('word-38')],
    exchanges: everyLesson,
  },
]
