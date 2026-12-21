import type { ScriptedRequest, ScriptedSitting } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'

const signOut = (headers: ScriptedRequest['headers']): ScriptedRequest => ({
  method: 'POST',
  path: '/auth/sign-out',
  headers,
})

const seedAnasSession = [
  `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'ana@example.com', 'x', '2026-12-01T08:00:00Z', 'es')`,
  `INSERT INTO sessions (token_digest, player_id, expires_at) VALUES
        (encode(sha256('live-session'), 'hex'), '${ana}', '2026-12-10T08:00:00Z'),
        (encode(sha256('expiring-session'), 'hex'), '${ana}', '2026-12-09T08:00:00Z')`,
]

const liveCookie = { cookie: 'session=live-session' }
const liveBearer = { authorization: 'Bearer live-session' }

export const postAuthSignOut: ReadonlyArray<ScriptedSitting> = [
  {
    instant: '2026-12-09T08:00:00Z',
    seeds: seedAnasSession,
    exchanges: [signOut(liveCookie), signOut(liveCookie)],
  },
  {
    instant: '2026-12-09T08:00:00Z',
    seeds: seedAnasSession,
    exchanges: [signOut(liveBearer), signOut(liveBearer)],
  },
  {
    instant: '2026-12-09T08:00:00Z',
    seeds: seedAnasSession,
    exchanges: [
      signOut({}),
      signOut({ cookie: 'session=no-such-session' }),
      signOut({ cookie: 'session=expiring-session' }),
      signOut({ cookie: 'session=no-such-session', ...liveBearer }),
      signOut({ cookie: 'session=', ...liveBearer }),
      signOut({ authorization: 'Basic live-session' }),
      signOut({ authorization: 'Bearer live session' }),
      { method: 'GET', path: '/auth/sign-out', headers: {} },
      { method: 'GET', path: '/auth/sign-out', headers: liveCookie },
      { method: 'GET', path: '/health', headers: liveCookie },
      { method: 'GET', path: '/no-such-path', headers: liveCookie },
      {
        method: 'POST',
        path: '/auth/verify-email',
        headers: liveCookie,
        body: '{"token":"token-nobody-was-sent"}',
      },
      signOut({ cookie: 'theme=dark', authorization: 'bearer  live-session' }),
    ],
  },
]
