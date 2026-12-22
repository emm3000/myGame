import type { RouteSittings, ScriptedRequest } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'
const instant = '2026-12-09T08:00:00Z'
const instantBetweenSeconds = '2026-12-09T08:00:00.120Z'

const seedAna: ReadonlyArray<string> = [
  `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'Ana@example.com', 'x', '2026-12-01T08:00:00Z', 'es')`,
  `INSERT INTO sessions (token_digest, player_id, expires_at) VALUES (encode(sha256('live-session'), 'hex'), '${ana}', '2026-12-10T08:00:00Z')`,
]

const enterCard = (wordId: string): string =>
  `INSERT INTO cards (player_id, word_id, state, step, entered_at) VALUES ('${ana}', '${wordId}', 'learning', 0, '2026-12-02T08:00:00Z')`

type ReviewedCard = {
  readonly stability: number
  readonly lastReviewAt: string
  readonly isRetained: boolean
}

const holdCardInReview = (
  wordId: string,
  { stability, lastReviewAt, isRetained }: ReviewedCard,
): string =>
  `INSERT INTO cards (player_id, word_id, state, stability, difficulty, last_review_at, last_rating, entered_at, retained_at) VALUES ('${ana}', '${wordId}', 'review', ${stability}, 5, '${lastReviewAt}', 'good', '2026-10-01T08:00:00Z', ${isRetained ? `'${lastReviewAt}'` : 'NULL'})`

const dueForRecall: ReviewedCard = {
  stability: 1,
  lastReviewAt: '2026-12-05T08:00:00Z',
  isRetained: false,
}

const dueForASentence: ReviewedCard = {
  stability: 30,
  lastReviewAt: '2026-10-20T08:00:00Z',
  isRetained: false,
}

const waiting: ReviewedCard = {
  stability: 8,
  lastReviewAt: '2026-12-08T09:30:00.456Z',
  isRetained: false,
}

const retained: ReviewedCard = {
  stability: 40,
  lastReviewAt: '2026-12-08T10:00:00Z',
  isRetained: true,
}

const nearItsReview: ReviewedCard = {
  stability: 1,
  lastReviewAt: '2026-12-08T09:00:00Z',
  isRetained: false,
}

const startBand = (band: number): string =>
  `INSERT INTO band_starts (player_id, band, started_at) VALUES ('${ana}', ${band}, '2026-12-02T08:00:00Z')`

const retainLesson = (lessonId: string): string =>
  `INSERT INTO retained_lessons (player_id, lesson_id, retained_at) VALUES ('${ana}', '${lessonId}', '2026-12-08T08:00:00Z')`

const placeOutOfBandTwo: ReadonlyArray<string> = [
  `INSERT INTO placements (player_id, kind, decided_at) VALUES ('${ana}', 'taken', '2026-12-02T08:00:00Z')`,
  `INSERT INTO placement_scores (player_id, band, score, taken_at) VALUES ('${ana}', 2, 30, '2026-12-02T08:10:00Z')`,
]

const everyWordId: ReadonlyArray<string> = [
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
]

const liveCookie = { cookie: 'session=live-session' }
const liveBearer = { authorization: 'Bearer live-session' }
const unknownCookie = { cookie: 'session=no-such-session' }

const askLearner = (
  method: 'GET' | 'HEAD',
  headers: ScriptedRequest['headers'],
): ScriptedRequest => ({ method, path: '/learner', headers })

const chooseNone: ScriptedRequest = {
  method: 'PUT',
  path: '/player/scaffold',
  headers: { 'content-type': 'application/json', ...liveBearer },
  body: '{"scaffold":"none"}',
}

export const getLearner: RouteSittings = [
  {
    instant,
    seeds: seedAna,
    exchanges: [
      askLearner('GET', {}),
      askLearner('HEAD', {}),
      askLearner('GET', unknownCookie),
      askLearner('GET', liveCookie),
      askLearner('GET', liveBearer),
      askLearner('HEAD', liveCookie),
      askLearner('HEAD', liveBearer),
      { ...askLearner('GET', liveBearer), path: '/learner/' },
      chooseNone,
      askLearner('GET', liveBearer),
    ],
  },
  {
    instant: instantBetweenSeconds,
    seeds: [
      ...seedAna,
      startBand(1),
      startBand(2),
      retainLesson('lesson-1'),
      holdCardInReview('lesson-1-1', retained),
      holdCardInReview('lesson-2-1', dueForASentence),
      enterCard('word-38'),
      enterCard('word-32'),
      holdCardInReview('word-60', dueForRecall),
      holdCardInReview('word-53', waiting),
      holdCardInReview('word-48', nearItsReview),
    ],
    exchanges: [
      askLearner('GET', liveBearer),
      askLearner('HEAD', liveBearer),
      chooseNone,
      askLearner('GET', liveBearer),
    ],
  },
  {
    instant,
    seeds: [
      ...seedAna,
      startBand(1),
      ...everyWordId.map((wordId) => holdCardInReview(wordId, waiting)),
    ],
    exchanges: [askLearner('GET', liveBearer)],
  },
  {
    instant,
    seeds: [...seedAna, ...everyWordId.map((wordId) => enterCard(wordId))],
    exchanges: [askLearner('GET', liveBearer)],
  },
  {
    instant,
    seeds: [
      ...seedAna,
      ...placeOutOfBandTwo,
      startBand(2),
      holdCardInReview('lesson-1-1', waiting),
      holdCardInReview('lesson-2-1', waiting),
    ],
    exchanges: [askLearner('GET', liveBearer)],
  },
]
