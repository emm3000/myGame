import type { RouteSittings, ScriptedRequest } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'
const instant = '2026-12-09T08:00:00Z'

const seedAna: ReadonlyArray<string> = [
  `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'Ana@example.com', 'x', '2026-12-01T08:00:00Z', 'es')`,
  `INSERT INTO sessions (token_digest, player_id, expires_at) VALUES (encode(sha256('live-session'), 'hex'), '${ana}', '2026-12-10T08:00:00Z')`,
]

const startBandOne = `INSERT INTO band_starts (player_id, band, started_at) VALUES ('${ana}', 1, '2026-12-02T08:00:00Z')`

const liveCookie = { cookie: 'session=live-session' }
const liveBearer = { authorization: 'Bearer live-session' }
const unknownCookie = { cookie: 'session=no-such-session' }

const skipAt = (path: string, headers: ScriptedRequest['headers']): ScriptedRequest => ({
  method: 'POST',
  path,
  headers,
})

const skip = (headers: ScriptedRequest['headers']): ScriptedRequest =>
  skipAt('/placement/skip', headers)

const readPlacement: ScriptedRequest = { method: 'GET', path: '/placement', headers: liveCookie }

export const postPlacementSkip: RouteSittings = [
  {
    instant,
    seeds: seedAna,
    exchanges: [
      skip({}),
      skip(unknownCookie),
      skipAt('/placement/%73kip', {}),
      skipAt('/placement/skip/', {}),
      readPlacement,
      skip(liveCookie),
      readPlacement,
      skip(liveCookie),
      skip(liveBearer),
    ],
  },
  {
    instant,
    seeds: [...seedAna, startBandOne],
    exchanges: [skip(liveCookie), skip(liveBearer)],
  },
]
