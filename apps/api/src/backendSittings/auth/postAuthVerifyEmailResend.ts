import type { RouteSittings, ScriptedRequest } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'

const resend = (headers: ScriptedRequest['headers']): ScriptedRequest => ({
  method: 'POST',
  path: '/auth/verify-email/resend',
  headers,
})

const seedAnasSession = `INSERT INTO sessions (token_digest, player_id, expires_at) VALUES (encode(sha256('live-session'), 'hex'), '${ana}', '2026-12-21T08:00:00Z')`

const liveCookie = { cookie: 'session=live-session' }
const liveBearer = { authorization: 'Bearer live-session' }

export const postAuthVerifyEmailResend: RouteSittings = [
  {
    instant: '2026-12-20T08:00:00Z',
    seeds: [
      `INSERT INTO players (id, email, password_hash, created_at, email_verified_at, scaffold) VALUES ('${ana}', 'ana@example.com', 'x', '2026-12-19T08:00:00Z', '2026-12-19T09:00:00Z', 'es')`,
      seedAnasSession,
    ],
    exchanges: [
      resend(liveCookie),
      { ...resend({ ...liveCookie, 'content-type': 'application/json' }), body: '{"token":' },
    ],
  },
  {
    instant: '2026-12-20T08:00:00Z',
    seeds: [
      `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'ana@example.com', 'x', '2026-12-19T08:00:00Z', 'es')`,
      `INSERT INTO account_tokens (token_digest, player_id, kind, expires_at) VALUES (encode(sha256('earlier-verify-token'), 'hex'), '${ana}', 'verify', '2026-12-21T08:00:00Z')`,
      seedAnasSession,
    ],
    exchanges: [
      resend({}),
      resend(liveCookie),
      resend(liveBearer),
      {
        method: 'POST',
        path: '/auth/verify-email',
        headers: { 'content-type': 'application/json' },
        body: '{"token":"earlier-verify-token"}',
      },
    ],
  },
]
