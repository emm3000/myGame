import type { ScriptedRequest, ScriptedSitting } from './recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'

const verifyEmailWith = (body: string): ScriptedRequest => ({
  method: 'POST',
  path: '/auth/verify-email',
  headers: { 'content-type': 'application/json' },
  body,
})

const verifyEmail = (token: string): ScriptedRequest => verifyEmailWith(JSON.stringify({ token }))

const unknownTokenSentWith = (headers: ScriptedRequest['headers']): ScriptedRequest => ({
  ...verifyEmail('token-nobody-was-sent'),
  headers,
})

export const backendSittings: ReadonlyArray<ScriptedSitting> = [
  {
    instant: '2026-12-20T08:00:00Z',
    seeds: [],
    exchanges: [{ method: 'GET', path: '/health', headers: {} }],
  },
  {
    instant: '2026-12-20T08:00:00Z',
    seeds: [
      `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'ana@example.com', 'x', '2026-12-19T08:00:00Z', 'es')`,
      `INSERT INTO account_tokens (token_digest, player_id, kind, expires_at) VALUES
        (encode(sha256('live-verify-token'), 'hex'), '${ana}', 'verify', '2026-12-21T08:00:00Z'),
        (encode(sha256('expiring-verify-token'), 'hex'), '${ana}', 'verify', '2026-12-20T08:00:00Z'),
        (encode(sha256('live-reset-token'), 'hex'), '${ana}', 'reset', '2026-12-20T09:00:00Z')`,
    ],
    exchanges: [
      verifyEmail('live-verify-token'),
      verifyEmail('token-nobody-was-sent'),
      verifyEmail('expiring-verify-token'),
      verifyEmail('live-reset-token'),
    ],
  },
  {
    instant: '2026-12-20T09:00:00Z',
    seeds: [
      `INSERT INTO players (id, email, password_hash, created_at, email_verified_at, scaffold) VALUES ('${ana}', 'ana@example.com', 'x', '2026-12-19T08:00:00Z', '2026-12-20T08:00:00Z', 'es')`,
      `INSERT INTO account_tokens (token_digest, player_id, kind, expires_at, used_at) VALUES (encode(sha256('live-verify-token'), 'hex'), '${ana}', 'verify', '2026-12-21T08:00:00Z', '2026-12-20T08:00:00Z')`,
    ],
    exchanges: [verifyEmail('live-verify-token')],
  },
  {
    instant: '2026-12-20T08:00:00Z',
    seeds: [
      `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'ana@example.com', 'x', '2026-12-19T08:00:00Z', 'es')`,
      `INSERT INTO account_tokens (token_digest, player_id, kind, expires_at) VALUES (encode(sha256('live-verify-token'), 'hex'), '${ana}', 'verify', '2026-12-21T08:00:00Z')`,
    ],
    exchanges: [
      verifyEmailWith('{"token":"live-verify-token","email":"ana@example.com"}'),
      verifyEmailWith('{"token":5}'),
      verifyEmailWith('{"token":5.5}'),
      verifyEmailWith('{"token":true}'),
      verifyEmailWith('{"token":null}'),
      verifyEmailWith('{"token":""}'),
      verifyEmailWith('{}'),
      verifyEmailWith(''),
      verifyEmailWith('null'),
      verifyEmailWith('["live-verify-token"]'),
      verifyEmailWith('"live-verify-token"'),
      verifyEmailWith('{"token":"live-verify-token"'),
      verifyEmailWith('{"token":"live-verify-token"} trailing'),
      verifyEmailWith('{"token":"live-verify-token"}{}'),
      verifyEmailWith('{"token":" "}'),
      unknownTokenSentWith({ 'content-type': 'text/plain' }),
      unknownTokenSentWith({ 'content-type': 'application/x-www-form-urlencoded' }),
      unknownTokenSentWith({ 'content-type': 'application/xml' }),
      unknownTokenSentWith({ 'content-type': 'not a media type' }),
      unknownTokenSentWith({}),
      verifyEmailWith('{"token":"token-nobody-was-sent","token":"live-verify-token"}'),
    ],
  },
]
