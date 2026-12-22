import type { RouteSittings, ScriptedRequest } from '#recordSittings'
import { typedSentenceSittings } from './typedSentenceSittings'

const ana = '00000000-0000-4000-8000-00000000000a'
const instant = '2026-12-09T08:00:00Z'
const enteredAt = '2026-12-02T08:00:00Z'
const eightDaysAgo = '2026-12-01T08:00:00Z'

const seedAnaUnder = (scaffold: 'es' | 'none'): ReadonlyArray<string> => [
  `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'Ana@example.com', 'x', '2026-12-01T08:00:00Z', '${scaffold}')`,
  `INSERT INTO sessions (token_digest, player_id, expires_at) VALUES (encode(sha256('live-session'), 'hex'), '${ana}', '2026-12-10T08:00:00Z')`,
]

const enterCard = (wordId: string, at: string = enteredAt): string =>
  `INSERT INTO cards (player_id, word_id, state, step, entered_at) VALUES ('${ana}', '${wordId}', 'learning', 0, '${at}')`

type ReviewedCard = {
  readonly state: 'learning' | 'review'
  readonly step: number | null
  readonly stability: number
  readonly difficulty: number
  readonly lastReviewAt: string
  readonly isRetained: boolean
}

const holdCard = (
  wordId: string,
  { state, step, stability, difficulty, lastReviewAt, isRetained }: ReviewedCard,
): string =>
  `INSERT INTO cards (player_id, word_id, state, step, stability, difficulty, last_review_at, last_rating, entered_at, retained_at) VALUES ('${ana}', '${wordId}', '${state}', ${step}, ${stability}, ${difficulty}, '${lastReviewAt}', 'good', '2026-11-01T08:00:00Z', ${isRetained ? `'${lastReviewAt}'` : 'NULL'})`

const onItsLastLearningStep: ReviewedCard = {
  state: 'learning',
  step: 1,
  stability: 7.517359325415191,
  difficulty: 4.748284761594571,
  lastReviewAt: eightDaysAgo,
  isRetained: false,
}

const stable: ReviewedCard = {
  state: 'review',
  step: null,
  stability: 20,
  difficulty: 5,
  lastReviewAt: '2026-12-08T08:00:00Z',
  isRetained: false,
}

const retained: ReviewedCard = { ...stable, isRetained: true }

const recalled: ReviewedCard = {
  state: 'review',
  step: null,
  stability: 5,
  difficulty: 5,
  lastReviewAt: eightDaysAgo,
  isRetained: false,
}

const showFrame = (wordId: string): string =>
  `INSERT INTO pending_reviews (player_id, word_id, hint_shown, shown_frame) VALUES ('${ana}', '${wordId}', false, 'This is my ____.')`

const showHint = (wordId: string): string =>
  `INSERT INTO pending_reviews (player_id, word_id, hint_shown, shown_frame) VALUES ('${ana}', '${wordId}', true, 'This is my ____.')`

const flowerChoice = '313feb56'
const glassChoice = '0e721dd6'
const plateChoice = '668ffaa8'
const giftChoice = 'fee08e39'
const dinnerChoiceOnItsStep = 'b8918fa8'

const liveCookie = { cookie: 'session=live-session' }
const liveBearer = { authorization: 'Bearer live-session' }
const unknownCookie = { cookie: 'session=no-such-session' }

const post = (
  wordId: string,
  body: string,
  headers: ScriptedRequest['headers'] = liveBearer,
): ScriptedRequest => ({
  method: 'POST',
  path: `/reviews/${wordId}/answer`,
  headers: { 'content-type': 'application/json', ...headers },
  body,
})

const answer = (
  wordId: string,
  text: string,
  headers: ScriptedRequest['headers'] = liveBearer,
): ScriptedRequest => post(wordId, JSON.stringify({ answer: text }), headers)

const malformedBodies: ReadonlyArray<string> = [
  '{}',
  '{"answer":null}',
  '{"answer":7}',
  '{"answer":1.5}',
  '{"answer":true}',
  '{"answer":["313feb56"]}',
  '{"answer":{}}',
  '{"answer":"313feb56","wordId":"word-48"}',
  '{"Answer":"313feb56"}',
  '{"answer":"313feb56"',
  '"313feb56"',
  'null',
  '[]',
  '',
]

const flower = '\u{1f33c}'

export const postReviewsWordIdAnswer: RouteSittings = [
  {
    instant,
    seeds: [...seedAnaUnder('es'), enterCard('word-48')],
    exchanges: [
      answer('word-48', flowerChoice, {}),
      answer('word-48', flowerChoice, unknownCookie),
      post('word-48', '{', {}),
      answer('', flowerChoice),
      { method: 'GET', path: '/reviews/word-48/answer', headers: liveBearer },
      { ...answer('word-48', flowerChoice), path: '/reviews/word-48/answer/' },
      ...malformedBodies.map((body) => post('word-48', body)),
      post('word-999', '{}'),
      answer('word-999', 'h'.repeat(101)),
      answer('word-48', 'h'.repeat(101)),
      answer('word-48', flower.repeat(101)),
      answer('word-48', 'h'.repeat(100)),
      answer('word-48', flower.repeat(100)),
      answer('word-48', flowerChoice, liveCookie),
    ],
  },
  {
    instant,
    seeds: [
      ...seedAnaUnder('es'),
      enterCard('word-1'),
      enterCard('word-38', '2026-12-09T08:00:00.001Z'),
      enterCard('word-48'),
      enterCard('word-32'),
    ],
    exchanges: [
      answer('word-999', flowerChoice),
      answer('word-1', flowerChoice),
      answer('word-53', giftChoice),
      answer('word-38', 'no-choice'),
      answer('word-48', 'word-48'),
      answer('word-48', ''),
      answer('word-48', flowerChoice.toUpperCase()),
      answer('word-48', ` ${flowerChoice}`),
      answer('word-48', giftChoice),
      answer('word-48', flowerChoice),
    ],
  },
  {
    instant,
    seeds: [
      ...seedAnaUnder('es'),
      enterCard('word-48'),
      showFrame('word-48'),
      enterCard('word-60'),
      enterCard('word-53'),
      holdCard('word-38', onItsLastLearningStep),
      holdCard('word-32', stable),
      holdCard('word-61', retained),
    ],
    exchanges: [
      answer('word-48', flowerChoice),
      answer('word-48', flowerChoice),
      answer('word-60', giftChoice),
      answer('word-53', giftChoice),
      answer('word%2D38', dinnerChoiceOnItsStep),
      answer('word-38', dinnerChoiceOnItsStep),
    ],
  },
  {
    instant,
    seeds: [
      ...seedAnaUnder('none'),
      enterCard('word-48'),
      enterCard('word-32'),
      enterCard('word-60'),
    ],
    exchanges: [
      answer('word-48', glassChoice),
      answer('word-32', glassChoice),
      answer('word-60', plateChoice),
    ],
  },
  {
    instant,
    seeds: [
      ...seedAnaUnder('es'),
      holdCard('word-38', recalled),
      holdCard('word-32', recalled),
      holdCard('word-48', recalled),
      holdCard('word-53', recalled),
      showFrame('word-53'),
      holdCard('word-60', recalled),
      showHint('word-60'),
      holdCard('word-61', recalled),
      showHint('word-61'),
      holdCard('word-62', recalled),
    ],
    exchanges: [
      answer('word-38', ' Dinner '),
      answer('word-38', 'dinner'),
      answer('word-32', 'dinner'),
      answer('word-48', ''),
      answer('word-53', 'gfit'),
      answer('word-53', 'present'),
      answer('word-60', 'plate'),
      answer('word-61', 'leavee'),
      answer('word-61', 'leavve'),
      answer('word-62', 'cleanup'),
      answer('word-62', 'clean up'),
    ],
  },
  {
    instant,
    seeds: [
      ...seedAnaUnder('none'),
      holdCard('word-38', recalled),
      holdCard('word-32', retained),
      holdCard('word-61', retained),
    ],
    exchanges: [answer('word-38', 'dinner')],
  },
  ...typedSentenceSittings,
]
