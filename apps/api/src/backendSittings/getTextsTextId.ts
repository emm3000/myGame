import type { RouteSittings, ScriptedRequest } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'
const instant = '2026-12-09T08:00:00Z'

const seedAna: ReadonlyArray<string> = [
  `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'Ana@example.com', 'x', '2026-12-01T08:00:00Z', 'es')`,
  `INSERT INTO sessions (token_digest, player_id, expires_at) VALUES (encode(sha256('live-session'), 'hex'), '${ana}', '2026-12-10T08:00:00Z')`,
]

const enterCards = (...wordIds: ReadonlyArray<string>): string =>
  `INSERT INTO cards (player_id, word_id, state, step, entered_at) SELECT '${ana}', word_id, 'learning', 0, '2026-12-02T08:00:00Z' FROM unnest(ARRAY[${wordIds.map((wordId) => `'${wordId}'`).join(', ')}]) AS word_id`

const reviewCard = (wordId: string, stability: number): string =>
  `INSERT INTO cards (player_id, word_id, state, stability, difficulty, last_review_at, last_rating, entered_at) VALUES ('${ana}', '${wordId}', 'review', ${stability}, 5, '2026-12-08T08:00:00Z', 'good', '2026-12-02T08:00:00Z')`

const reachLessonOne: ReadonlyArray<string> = [enterCards('lesson-1-1')]

const reachLessonThree: ReadonlyArray<string> = [
  reviewCard('lesson-1-1', 7),
  reviewCard('lesson-2-1', 30),
  reviewCard('word-38', 1),
  reviewCard('word-32', 1),
  enterCards('word-60', 'word-53', 'word-48', 'word-61'),
]

const placeOutOfBothBands: ReadonlyArray<string> = [
  `INSERT INTO placements (player_id, kind, decided_at) VALUES ('${ana}', 'taken', '2026-12-02T08:00:00Z')`,
  `INSERT INTO placement_scores (player_id, band, score, taken_at) VALUES ('${ana}', 1, 30, '2026-12-02T08:10:00Z'), ('${ana}', 2, 30, '2026-12-02T08:20:00Z')`,
]

const liveCookie = { cookie: 'session=live-session' }
const liveBearer = { authorization: 'Bearer live-session' }
const unknownCookie = { cookie: 'session=no-such-session' }

const askText = (
  method: 'GET' | 'HEAD',
  textId: string,
  headers: ScriptedRequest['headers'],
): ScriptedRequest => ({ method, path: `/texts/${textId}`, headers })

const chooseNone: ScriptedRequest = {
  method: 'PUT',
  path: '/player/scaffold',
  headers: { 'content-type': 'application/json', ...liveBearer },
  body: '{"scaffold":"none"}',
}

const everyText: ReadonlyArray<ScriptedRequest> = ['text-1', 'text-2'].map((textId) =>
  askText('GET', textId, liveBearer),
)

export const getTextsTextId: RouteSittings = [
  {
    instant,
    seeds: [...seedAna, ...reachLessonOne],
    exchanges: [
      askText('GET', 'text-1', {}),
      askText('HEAD', 'text-1', {}),
      askText('GET', 'text-1', unknownCookie),
      askText('GET', 'text-999', {}),
      askText('GET', 'text-1', liveCookie),
      askText('HEAD', 'text-1', liveBearer),
      askText('GET', 'text-2', liveBearer),
      askText('HEAD', 'text-2', liveBearer),
      askText('GET', 'text-999', liveBearer),
      askText('GET', 'text%2D1', liveBearer),
      askText('GET', 'text-1/', liveBearer),
      askText('GET', '', liveBearer),
      askText('GET', '', {}),
    ],
  },
  {
    instant,
    seeds: seedAna,
    exchanges: everyText,
  },
  {
    instant,
    seeds: [...seedAna, ...reachLessonThree],
    exchanges: [...everyText, chooseNone, ...everyText],
  },
  {
    instant,
    seeds: [...seedAna, ...reachLessonOne, ...placeOutOfBothBands],
    exchanges: everyText,
  },
]
