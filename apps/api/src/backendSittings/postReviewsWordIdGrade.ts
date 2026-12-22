import type { RouteSittings, ScriptedRequest } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'
const instant = '2026-12-09T08:00:00Z'
const eightDaysAgo = '2026-12-01T08:00:00Z'

const seedAnaUnder = (scaffold: 'es' | 'none'): ReadonlyArray<string> => [
  `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'Ana@example.com', 'x', '2026-12-01T08:00:00Z', '${scaffold}')`,
  `INSERT INTO sessions (token_digest, player_id, expires_at) VALUES (encode(sha256('live-session'), 'hex'), '${ana}', '2026-12-10T08:00:00Z')`,
]

type ReviewedCard = {
  readonly stability: number
  readonly lastReviewAt: string
  readonly isRetained: boolean
}

const dueAsASentence: ReviewedCard = {
  stability: 7,
  lastReviewAt: eightDaysAgo,
  isRetained: false,
}
const dueAsARecall: ReviewedCard = { ...dueAsASentence, stability: 5 }
const dueAMillisecondLater: ReviewedCard = {
  ...dueAsASentence,
  lastReviewAt: '2026-12-02T08:00:00.001Z',
}
const retainedAndDue: ReviewedCard = { ...dueAsASentence, isRetained: true }
const retainedAndNotDue: ReviewedCard = {
  stability: 20,
  lastReviewAt: '2026-12-08T08:00:00Z',
  isRetained: true,
}

const holdCard = (
  wordId: string,
  { stability, lastReviewAt, isRetained }: ReviewedCard = dueAsASentence,
): string =>
  `INSERT INTO cards (player_id, word_id, state, step, stability, difficulty, last_review_at, last_rating, entered_at, retained_at) VALUES ('${ana}', '${wordId}', 'review', NULL, ${stability}, 5, '${lastReviewAt}', 'good', '2026-11-01T08:00:00Z', ${isRetained ? `'${lastReviewAt}'` : 'NULL'})`

type Waiting = {
  readonly typed?: string
  readonly isHintShown?: boolean
}

const waitOn = (wordId: string, { typed, isHintShown = false }: Waiting): string =>
  `INSERT INTO pending_reviews (player_id, word_id, hint_shown, shown_frame, typed_sentence) VALUES ('${ana}', '${wordId}', ${isHintShown}, 'This is my ____.', ${typed === undefined ? 'NULL' : `'${typed}'`})`

const liveCookie = { cookie: 'session=live-session' }
const liveBearer = { authorization: 'Bearer live-session' }
const unknownCookie = { cookie: 'session=no-such-session' }

const post = (
  wordId: string,
  body: string,
  headers: ScriptedRequest['headers'] = liveBearer,
): ScriptedRequest => ({
  method: 'POST',
  path: `/reviews/${wordId}/grade`,
  headers: { 'content-type': 'application/json', ...headers },
  body,
})

const grade = (
  wordId: string,
  given: 'close' | 'missed',
  headers: ScriptedRequest['headers'] = liveBearer,
): ScriptedRequest => post(wordId, JSON.stringify({ grade: given }), headers)

const readLearner: ScriptedRequest = { method: 'GET', path: '/learner', headers: liveBearer }

const malformedBodies: ReadonlyArray<string> = [
  '{}',
  '{"grade":null}',
  '{"grade":"good"}',
  '{"grade":"CLOSE"}',
  '{"grade":" close"}',
  '{"grade":""}',
  '{"grade":"0"}',
  '{"grade":0}',
  '{"grade":1.5}',
  '{"grade":true}',
  '{"grade":["close"]}',
  '{"grade":{}}',
  '{"grade":"close","answer":"This my glass"}',
  '{"Grade":"close"}',
  '{"grade":"close"',
  '"close"',
  'null',
  '[]',
  '',
]

export const postReviewsWordIdGrade: RouteSittings = [
  {
    instant,
    seeds: [
      ...seedAnaUnder('es'),
      holdCard('word-32'),
      waitOn('word-32', { typed: 'This my glass' }),
    ],
    exchanges: [
      grade('word-32', 'close', {}),
      grade('word-32', 'close', unknownCookie),
      post('word-32', '{', {}),
      grade('', 'close'),
      { method: 'GET', path: '/reviews/word-32/grade', headers: liveBearer },
      { ...grade('word-32', 'close'), path: '/reviews/word-32/grade/' },
      ...malformedBodies.map((body) => post('word-32', body)),
      post('word-999', '{}'),
      grade('word%2D32', 'close', liveCookie),
      grade('word-32', 'missed'),
    ],
  },
  {
    instant,
    seeds: [
      ...seedAnaUnder('es'),
      holdCard('word-1'),
      holdCard('word-38', dueAMillisecondLater),
      waitOn('word-38', { typed: 'Come home dinner' }),
      holdCard('word-48'),
      holdCard('word-53'),
      waitOn('word-53', { isHintShown: true }),
      holdCard('word-60', dueAsARecall),
      waitOn('word-60', {}),
    ],
    exchanges: [
      grade('word-999', 'close'),
      grade('word-1', 'close'),
      grade('word-32', 'close'),
      grade('word-38', 'close'),
      grade('word-48', 'close'),
      grade('word-53', 'missed'),
      grade('word-60', 'missed'),
    ],
  },
  {
    instant,
    seeds: [
      ...seedAnaUnder('none'),
      holdCard('word-32'),
      waitOn('word-32', { typed: '' }),
      holdCard('word-53'),
      waitOn('word-53', { typed: 'This is present', isHintShown: true }),
    ],
    exchanges: [grade('word-32', 'missed'), grade('word-53', 'close')],
  },
  {
    instant,
    seeds: [
      ...seedAnaUnder('es'),
      holdCard('word-32', retainedAndDue),
      waitOn('word-32', { typed: 'This my glass' }),
      holdCard('word-38', retainedAndNotDue),
    ],
    exchanges: [readLearner, grade('word-32', 'close'), readLearner],
  },
]
