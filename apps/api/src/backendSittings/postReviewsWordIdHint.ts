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
  `INSERT INTO cards (player_id, word_id, state, step, stability, difficulty, last_review_at, last_rating, entered_at) VALUES ('${ana}', '${wordId}', '${state}', ${step}, ${stability}, 5, '${lastReviewAt}', '${lastRating}', '2026-12-01T08:00:00Z')`

const inReview = (stability: number, lastReviewAt: string): ReviewedCard => ({
  state: 'review',
  step: null,
  stability,
  lastReviewAt,
  lastRating: 'good',
})

const dueThisInstant = inReview(1, '2026-12-08T08:00:00Z')
const dueAMillisecondLater = inReview(1, '2026-12-08T08:00:00.001Z')
const dueAsASentence = inReview(7, '2026-12-02T08:00:00Z')

const dueOnItsLearningStep: ReviewedCard = {
  state: 'learning',
  step: 1,
  stability: 2.5,
  lastReviewAt: '2026-12-09T07:00:00Z',
  lastRating: 'good',
}

const dueAfterAMiss: ReviewedCard = {
  state: 'relearning',
  step: 0,
  stability: 1.5,
  lastReviewAt: '2026-12-09T07:00:00Z',
  lastRating: 'again',
}

const waitOn = (
  wordId: string,
  { nearMiss, typedSentence }: { readonly nearMiss?: string; readonly typedSentence?: string },
): string => {
  const quoted = (text: string | undefined): string => (text === undefined ? 'NULL' : `'${text}'`)
  return `INSERT INTO pending_reviews (player_id, word_id, hint_shown, shown_frame, near_miss_answer, typed_sentence) VALUES ('${ana}', '${wordId}', false, 'This is my ____.', ${quoted(nearMiss)}, ${quoted(typedSentence)})`
}

const liveCookie = { cookie: 'session=live-session' }
const liveBearer = { authorization: 'Bearer live-session' }
const unknownCookie = { cookie: 'session=no-such-session' }

const askHint = (
  wordId: string,
  headers: ScriptedRequest['headers'] = liveBearer,
): ScriptedRequest => ({ method: 'POST', path: `/reviews/${wordId}/hint`, headers })

export const postReviewsWordIdHint: RouteSittings = [
  {
    instant,
    seeds: [...seedAna, holdCard('word-38', dueThisInstant)],
    exchanges: [
      askHint('word-38', {}),
      askHint('word-38', unknownCookie),
      askHint('word-999', {}),
      askHint('', {}),
      askHint(''),
      { ...askHint('word-38'), method: 'GET' },
      { ...askHint('word-38'), path: '/reviews/word-38/hint/' },
      askHint('word-38', liveCookie),
      askHint('word%2D38'),
      { ...askHint('word-38'), body: '{' },
    ],
  },
  {
    instant,
    seeds: [
      ...seedAna,
      enterCard('word-60'),
      holdCard('word-48', dueOnItsLearningStep),
      holdCard('word-38', dueAMillisecondLater),
      holdCard('word-32', dueAsASentence),
      waitOn('word-32', { typedSentence: 'This is my glass' }),
      enterCard('word-1'),
    ],
    exchanges: [
      askHint('word-999'),
      askHint('word-1'),
      askHint('word-53'),
      askHint('word-38'),
      askHint('word-60'),
      askHint('word-48'),
      askHint('word-32'),
      askHint('word-32'),
    ],
  },
  {
    instant,
    seeds: [
      ...seedAna,
      holdCard('word-38', dueThisInstant),
      holdCard('word-62', dueThisInstant),
      holdCard('word-53', dueAfterAMiss),
      waitOn('word-53', { nearMiss: 'gfit' }),
      holdCard('word-32', dueAsASentence),
      waitOn('word-32', {}),
    ],
    exchanges: [
      askHint('word-38'),
      askHint('word-38'),
      askHint('word-62'),
      askHint('word-53'),
      askHint('word-53'),
      askHint('word-32'),
    ],
  },
]
