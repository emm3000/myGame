import type { ScriptedRequest, ScriptedSitting } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'
const instant = '2026-12-09T08:00:00Z'

const seedAnaUnder = (scaffold: 'es' | 'none'): ReadonlyArray<string> => [
  `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'Ana@example.com', 'x', '2026-12-01T08:00:00Z', '${scaffold}')`,
  `INSERT INTO sessions (token_digest, player_id, expires_at) VALUES (encode(sha256('live-session'), 'hex'), '${ana}', '2026-12-10T08:00:00Z')`,
]

const holdCardDueAsASentence = (wordId: string): string =>
  `INSERT INTO cards (player_id, word_id, state, step, stability, difficulty, last_review_at, last_rating, entered_at) VALUES ('${ana}', '${wordId}', 'review', NULL, 7, 5, '2026-12-01T08:00:00Z', 'good', '2026-11-01T08:00:00Z')`

type Waiting = {
  readonly frame?: string
  readonly isHintShown?: boolean
  readonly typed?: string
}

const quoted = (text: string | undefined): string =>
  text === undefined ? 'NULL' : `'${text.replaceAll("'", "''")}'`

const waitOn = (wordId: string, { frame, isHintShown = false, typed }: Waiting): string =>
  `INSERT INTO pending_reviews (player_id, word_id, hint_shown, shown_frame, typed_sentence) VALUES ('${ana}', '${wordId}', ${isHintShown}, ${quoted(frame)}, ${quoted(typed)})`

const answer = (wordId: string, text: string): ScriptedRequest => ({
  method: 'POST',
  path: `/reviews/${wordId}/answer`,
  headers: { 'content-type': 'application/json', authorization: 'Bearer live-session' },
  body: JSON.stringify({ answer: text }),
})

const flower = '\u{1f33c}'

export const typedSentenceSittings: ReadonlyArray<ScriptedSitting> = [
  {
    instant,
    seeds: [
      ...seedAnaUnder('es'),
      ...['word-32', 'word-38', 'word-48', 'word-53', 'word-60', 'word-61', 'word-62'].map(
        holdCardDueAsASentence,
      ),
      waitOn('word-38', { frame: 'This is my ____.' }),
      waitOn('word-48', { typed: 'She left with flower' }),
      waitOn('word-53', { frame: 'This is my ____.' }),
      waitOn('word-60', { frame: "It's a glass ____.", isHintShown: true }),
      waitOn('word-61', { frame: 'We ____ after dinner.' }),
      waitOn('word-62', { frame: 'Can you ____ ____ the kitchen?' }),
    ],
    exchanges: [
      answer('word-32', 'This is my glass.'),
      answer('word-38', 'This is my dinner.'),
      answer('word-48', 'She left with a flower.'),
      answer('word-53', 'This is gifts, my friend'),
      answer('word-53', 'This is my gift.'),
      answer('word-60', 'it\u2019s a GLASS plate'),
      answer('word-61', ' \u201cWe  leave, after dinner!\u201d '),
      answer('word-62', ''),
    ],
  },
  {
    instant,
    seeds: [
      ...seedAnaUnder('none'),
      holdCardDueAsASentence('word-32'),
      waitOn('word-32', { frame: 'This is my ____.' }),
      holdCardDueAsASentence('word-53'),
      waitOn('word-53', { frame: 'This is my ____.' }),
    ],
    exchanges: [answer('word-32', flower.repeat(100)), answer('word-53', 'this is my gift')],
  },
]
