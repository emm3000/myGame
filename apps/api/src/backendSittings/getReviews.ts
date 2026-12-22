import type { RouteSittings, ScriptedRequest } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'
const instant = '2026-12-09T08:00:00Z'

const seedAna: ReadonlyArray<string> = [
  `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'Ana@example.com', 'x', '2026-12-01T08:00:00Z', 'es')`,
  `INSERT INTO sessions (token_digest, player_id, expires_at) VALUES (encode(sha256('live-session'), 'hex'), '${ana}', '2026-12-10T08:00:00Z')`,
]

const enterCard = (wordId: string, enteredAt: string): string =>
  `INSERT INTO cards (player_id, word_id, state, step, entered_at) VALUES ('${ana}', '${wordId}', 'learning', 0, '${enteredAt}')`

const holdCardInReview = (wordId: string, stability: number, lastReviewAt: string): string =>
  `INSERT INTO cards (player_id, word_id, state, step, stability, difficulty, last_review_at, last_rating, entered_at) VALUES ('${ana}', '${wordId}', 'review', NULL, ${stability}, 5, '${lastReviewAt}', 'good', '2026-11-01T08:00:00Z')`

const recallStability = 3
const sentenceStability = 7

const waitOnSentence = (wordId: string, shownFrame: string, typed: string): string =>
  `INSERT INTO pending_reviews (player_id, word_id, hint_shown, shown_frame, typed_sentence) VALUES ('${ana}', '${wordId}', false, '${shownFrame}', '${typed}')`

const liveCookie = { cookie: 'session=live-session' }
const liveBearer = { authorization: 'Bearer live-session' }
const unknownCookie = { cookie: 'session=no-such-session' }

const askReviews = (
  method: 'GET' | 'HEAD',
  headers: ScriptedRequest['headers'] = liveBearer,
): ScriptedRequest => ({ method, path: '/reviews', headers })

const typeSentence = (wordId: string, answer: string): ScriptedRequest => ({
  method: 'POST',
  path: `/reviews/${wordId}/answer`,
  headers: { 'content-type': 'application/json', ...liveBearer },
  body: JSON.stringify({ answer }),
})

const chooseNone: ScriptedRequest = {
  method: 'PUT',
  path: '/player/scaffold',
  headers: { 'content-type': 'application/json', ...liveBearer },
  body: '{"scaffold":"none"}',
}

export const getReviews: RouteSittings = [
  {
    instant,
    seeds: seedAna,
    exchanges: [
      askReviews('GET', {}),
      askReviews('HEAD', {}),
      askReviews('GET', unknownCookie),
      askReviews('GET', liveCookie),
      askReviews('GET'),
      askReviews('HEAD'),
      { ...askReviews('GET'), path: '/reviews/' },
    ],
  },
  {
    instant,
    seeds: [
      ...seedAna,
      holdCardInReview('word-38', 5, '2026-12-08T08:00:00Z'),
      holdCardInReview('word-32', 2, '2026-12-08T08:00:00.120Z'),
    ],
    exchanges: [askReviews('GET')],
  },
  {
    instant,
    seeds: [
      ...seedAna,
      enterCard('word-60', '2026-12-02T08:00:00Z'),
      enterCard('word-53', '2026-12-02T08:00:00Z'),
      enterCard('lesson-2-1', '2026-12-03T08:00:00Z'),
      holdCardInReview('word-38', recallStability, '2026-12-01T08:00:00.345Z'),
      holdCardInReview('word-32', sentenceStability, '2026-12-01T08:00:00Z'),
      holdCardInReview('word-48', sentenceStability, '2026-12-01T09:00:00Z'),
      waitOnSentence('word-48', 'She left with a ____.', 'She left with flower'),
      holdCardInReview('word-61', sentenceStability, '2026-12-08T08:00:00Z'),
    ],
    exchanges: [askReviews('GET'), chooseNone, askReviews('GET')],
  },
  {
    instant,
    seeds: [...seedAna, holdCardInReview('word-32', sentenceStability, '2026-12-01T08:00:00Z')],
    exchanges: [
      typeSentence('word-32', 'This my glass now'),
      askReviews('HEAD'),
      typeSentence('word-32', 'This my glass now'),
      askReviews('GET'),
    ],
  },
  {
    instant,
    seeds: [
      ...seedAna,
      enterCard('word-1', '2026-12-02T08:00:00Z'),
      enterCard('word-48', '2026-12-02T08:00:00Z'),
    ],
    exchanges: [askReviews('GET')],
  },
]
