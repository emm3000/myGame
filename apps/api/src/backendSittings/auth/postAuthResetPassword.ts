import type { RouteSittings, ScriptedRequest } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'

const resetPasswordWith = (body: string): ScriptedRequest => ({
  method: 'POST',
  path: '/auth/reset-password',
  headers: { 'content-type': 'application/json' },
  body,
})

const resetPassword = (token: string, password = 'acero-y-trigo'): ScriptedRequest =>
  resetPasswordWith(JSON.stringify({ token, password }))

export const postAuthResetPassword: RouteSittings = [
  {
    instant: '2026-12-20T08:00:00Z',
    seeds: [
      `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'ana@example.com', 'x', '2026-12-19T08:00:00Z', 'es')`,
      `INSERT INTO sessions (token_digest, player_id, expires_at) VALUES (encode(sha256('phone-session'), 'hex'), '${ana}', '2027-01-19T08:00:00Z')`,
      `INSERT INTO account_tokens (token_digest, player_id, kind, expires_at, used_at) VALUES
        (encode(sha256('live-reset-token'), 'hex'), '${ana}', 'reset', '2026-12-20T09:00:00Z', NULL),
        (encode(sha256('used-reset-token'), 'hex'), '${ana}', 'reset', '2026-12-20T09:00:00Z', '2026-12-20T07:59:00Z'),
        (encode(sha256('expiring-reset-token'), 'hex'), '${ana}', 'reset', '2026-12-20T08:00:00Z', NULL),
        (encode(sha256('live-verify-token'), 'hex'), '${ana}', 'verify', '2026-12-21T08:00:00Z', NULL)`,
    ],
    exchanges: [
      resetPassword('used-reset-token'),
      resetPassword('expiring-reset-token'),
      resetPassword('token-nobody-was-sent'),
      resetPassword('live-verify-token'),
      resetPassword('live-reset-token', 'corta77'),
      resetPassword('live-reset-token', '🌾🌾🌾🌾'),
      resetPassword('live-reset-token', ''),
      resetPasswordWith(
        '{"token":"live-reset-token","password":"acero-y-trigo","email":"ana@example.com"}',
      ),
      resetPasswordWith('{"password":"acero-y-trigo"}'),
      resetPasswordWith('{"token":"","password":"acero-y-trigo"}'),
      resetPasswordWith('{"token":"live-reset-token"}'),
      resetPasswordWith('{"token":"live-reset-token","password":null}'),
      resetPasswordWith('{"token":"live-reset-token","password":1234567890}'),
      resetPasswordWith('{"token":"live-reset-token","password":"acero-y-trigo"'),
      resetPassword('live-reset-token', '        '),
      {
        method: 'POST',
        path: '/auth/sign-out',
        headers: { authorization: 'Bearer phone-session' },
      },
      resetPassword('live-reset-token'),
    ],
  },
]
