import type { RouteSittings, ScriptedRequest } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'
const ben = '00000000-0000-4000-8000-00000000000b'

const forgotPasswordWith = (body: string): ScriptedRequest => ({
  method: 'POST',
  path: '/auth/forgot-password',
  headers: { 'content-type': 'application/json' },
  body,
})

const forgotPassword = (email: string): ScriptedRequest =>
  forgotPasswordWith(JSON.stringify({ email }))

const resetPassword = (token: string): ScriptedRequest => ({
  method: 'POST',
  path: '/auth/reset-password',
  headers: { 'content-type': 'application/json' },
  body: JSON.stringify({ token, password: 'acero-y-trigo' }),
})

export const postAuthForgotPassword: RouteSittings = [
  {
    instant: '2026-12-20T08:00:00Z',
    seeds: [
      `INSERT INTO players (id, email, password_hash, created_at, email_verified_at, scaffold) VALUES
        ('${ana}', 'ana@example.com', 'x', '2026-12-19T08:00:00Z', '2026-12-19T09:00:00Z', 'es'),
        ('${ben}', 'ben@example.com', 'x', '2026-12-19T08:00:00Z', NULL, 'none')`,
    ],
    exchanges: [
      forgotPassword('nobody@example.com'),
      forgotPassword('ben@example.com'),
      forgotPassword('ana'),
      forgotPassword(''),
      forgotPasswordWith('{"email":"ana@example.com","password":"acero-y-trigo"}'),
      forgotPasswordWith('{}'),
      forgotPasswordWith('{"email":null}'),
      forgotPasswordWith('{"email":"ana@example.com"'),
      forgotPasswordWith(''),
      resetPassword('record-token-1'),
      forgotPassword('ana@example.com'),
      forgotPassword('Ana@example.com'),
      resetPassword('record-token-1'),
      resetPassword('record-token-2'),
    ],
  },
]
