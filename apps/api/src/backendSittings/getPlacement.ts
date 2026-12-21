import type { RouteSittings, ScriptedRequest } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'
const instant = '2026-12-09T08:00:00Z'

const seedAna: ReadonlyArray<string> = [
  `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'Ana@example.com', 'x', '2026-12-01T08:00:00Z', 'es')`,
  `INSERT INTO sessions (token_digest, player_id, expires_at) VALUES (encode(sha256('live-session'), 'hex'), '${ana}', '2026-12-10T08:00:00Z')`,
]

const startBandOne = `INSERT INTO band_starts (player_id, band, started_at) VALUES ('${ana}', 1, '2026-12-02T08:00:00Z')`

const skipPlacement = `INSERT INTO placements (player_id, kind, decided_at) VALUES ('${ana}', 'skipped', '2026-12-02T08:00:00Z')`

const askPlacement = (
  method: 'GET' | 'HEAD',
  headers: ScriptedRequest['headers'],
): ScriptedRequest => ({ method, path: '/placement', headers })

const liveCookie = { cookie: 'session=live-session' }
const liveBearer = { authorization: 'Bearer live-session' }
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
]
