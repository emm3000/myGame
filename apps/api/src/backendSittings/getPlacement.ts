import type { RouteSittings, ScriptedRequest } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'
const instant = '2026-12-09T08:00:00Z'

const seedAna: ReadonlyArray<string> = [
  `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'Ana@example.com', 'x', '2026-12-01T08:00:00Z', 'es')`,
  `INSERT INTO sessions (token_digest, player_id, expires_at) VALUES (encode(sha256('live-session'), 'hex'), '${ana}', '2026-12-10T08:00:00Z')`,
]

const startBandOne = `INSERT INTO band_starts (player_id, band, started_at) VALUES ('${ana}', 1, '2026-12-02T08:00:00Z')`

const skipPlacement = `INSERT INTO placements (player_id, kind, decided_at) VALUES ('${ana}', 'skipped', '2026-12-02T08:00:00Z')`

const takePlacement = (wordIds: ReadonlyArray<string>): ReadonlyArray<string> => [
  `INSERT INTO placements (player_id, kind, decided_at) VALUES ('${ana}', 'taken', '2026-12-02T08:00:00Z')`,
  ...wordIds.map(
    (wordId, index) =>
      `INSERT INTO placement_words (player_id, band, position, word_id) VALUES ('${ana}', 1, ${index + 1}, '${wordId}')`,
  ),
]

const drawBandTwo = `INSERT INTO placement_words (player_id, band, position, word_id) VALUES ('${ana}', 2, 1, 'word-32'), ('${ana}', 2, 2, 'word-33')`

const scoreBand = (band: number, score: number, takenAt: string): string =>
  `INSERT INTO placement_scores (player_id, band, score, taken_at) VALUES ('${ana}', ${band}, ${score}, '${takenAt}')`

const takeTwoBands: ReadonlyArray<string> = [...takePlacement(['word-1']), drawBandTwo]
const wholeSecond = '2026-12-02T08:10:00Z'
const withMicroseconds = '2026-12-02T08:20:00.120987Z'

const twoWordsOfOneGloss = ['word-1', 'word-2']
const drawnWords = [...twoWordsOfOneGloss, 'word-gone', 'word-3', 'word-4', 'word-5', 'word-6']

const askPlacement = (
  method: 'GET' | 'HEAD',
  headers: ScriptedRequest['headers'],
): ScriptedRequest => ({ method, path: '/placement', headers })

const liveCookie = { cookie: 'session=live-session' }
const liveBearer = { authorization: 'Bearer live-session' }
const chooseNone: ScriptedRequest = {
  method: 'PUT',
  path: '/player/scaffold',
  headers: { 'content-type': 'application/json', ...liveBearer },
  body: '{"scaffold":"none"}',
}
const unknownCookie = { cookie: 'session=no-such-session' }

export const getPlacement: RouteSittings = [
  {
    instant,
    seeds: seedAna,
    exchanges: [
      askPlacement('GET', liveCookie),
      askPlacement('GET', liveBearer),
      askPlacement('HEAD', liveCookie),
      askPlacement('HEAD', liveBearer),
      askPlacement('GET', {}),
      askPlacement('HEAD', {}),
      askPlacement('GET', unknownCookie),
      askPlacement('HEAD', unknownCookie),
    ],
  },
  {
    instant,
    seeds: [...seedAna, startBandOne],
    exchanges: [askPlacement('GET', liveCookie), askPlacement('HEAD', liveBearer)],
  },
  {
    instant,
    seeds: [...seedAna, skipPlacement],
    exchanges: [askPlacement('GET', liveCookie), askPlacement('HEAD', liveBearer)],
  },
  {
    instant,
    seeds: [...seedAna, ...takePlacement(drawnWords)],
    exchanges: [
      askPlacement('GET', liveCookie),
      askPlacement('GET', liveBearer),
      askPlacement('HEAD', liveBearer),
      chooseNone,
      askPlacement('GET', liveBearer),
    ],
  },
  {
    instant,
    seeds: [...seedAna, ...takePlacement(drawnWords), startBandOne],
    exchanges: [askPlacement('GET', liveBearer)],
  },
  {
    instant,
    seeds: [...seedAna, ...takePlacement(['word-gone'])],
    exchanges: [askPlacement('GET', liveBearer)],
  },
  {
    instant,
    seeds: [...seedAna, ...takeTwoBands, scoreBand(1, 28, wholeSecond)],
    exchanges: [askPlacement('GET', liveBearer)],
  },
  {
    instant,
    seeds: [...seedAna, ...takeTwoBands, scoreBand(1, 29, wholeSecond)],
    exchanges: [askPlacement('GET', liveBearer)],
  },
  {
    instant,
    seeds: [
      ...seedAna,
      ...takeTwoBands,
      scoreBand(2, 12, withMicroseconds),
      scoreBand(1, 30, wholeSecond),
    ],
    exchanges: [askPlacement('GET', liveBearer)],
  },
]
