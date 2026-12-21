import type { RouteSittings, ScriptedRequest } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'
const instant = '2026-12-09T08:00:00Z'

const seedAna: ReadonlyArray<string> = [
  `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'Ana@example.com', 'x', '2026-12-01T08:00:00Z', 'es')`,
  `INSERT INTO sessions (token_digest, player_id, expires_at) VALUES (encode(sha256('live-session'), 'hex'), '${ana}', '2026-12-10T08:00:00Z')`,
]

const liveCookie = { cookie: 'session=live-session' }
const liveBearer = { authorization: 'Bearer live-session' }

const changeWith = (body: string, session: ScriptedRequest['headers']): ScriptedRequest => ({
  method: 'PUT',
  path: '/player/scaffold',
  headers: { 'content-type': 'application/json', ...session },
  body,
})

export const putPlayerScaffold: RouteSittings = [
  {
    instant,
    seeds: seedAna,
    exchanges: [
      changeWith('{"scaffold":"none"}', liveCookie),
      changeWith('{"scaffold":"none"}', liveBearer),
      changeWith('{"scaffold":"es"}', liveBearer),
    ],
  },
  {
    instant,
    seeds: seedAna,
    exchanges: [
      changeWith('{"scaffold":"fr"}', liveCookie),
      changeWith('{"scaffold":"fr"}', liveBearer),
      changeWith('{"scaffold":"ES"}', liveBearer),
      changeWith('{"scaffold":" es "}', liveBearer),
      changeWith('{"scaffold":""}', liveBearer),
      changeWith('{"scaffold":"0"}', liveBearer),
      changeWith('{"scaffold":0}', liveBearer),
      changeWith('{"scaffold":null}', liveBearer),
      changeWith('{}', liveBearer),
      changeWith('{"scaffold":"none","email":"ana@example.com"}', liveBearer),
      changeWith('{"scaffold":"none"', liveBearer),
      changeWith('{"scaffold":"none"', {}),
      changeWith('{"scaffold":"none"}', liveBearer),
    ],
  },
]
