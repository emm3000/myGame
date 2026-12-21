import type { RouteSittings, ScriptedRequest } from '#recordSittings'

const password = 'piedra-y-oro'
const ana = { email: 'Ana@example.com', password, scaffold: 'es' }
const ben = { email: 'ben@example.com', password, scaffold: 'none' }

const post = (path: string, body: string): ScriptedRequest => ({
  method: 'POST',
  path,
  headers: { 'content-type': 'application/json' },
  body,
})

export const signUpSittings = (path: string): RouteSittings => {
  const signUp = (request: Readonly<Record<string, unknown>>): ScriptedRequest =>
    post(path, JSON.stringify(request))

  return [
    {
      instant: '2026-12-20T08:00:00Z',
      seeds: [],
      exchanges: [
        signUp({ ...ana, remember: true }),
        post('/auth/verify-email', '{"token":"record-token-2"}'),
        post('/auth/sign-in', JSON.stringify({ email: ana.email, password })),
        signUp({ ...ana, email: 'aNA@EXAMPLE.com' }),
        signUp({ ...ben, email: 'not-an-email' }),
        signUp({ ...ben, email: ' ben@example.com' }),
        signUp({ ...ben, email: 'ben@example.com\n' }),
        signUp({ ...ben, password: 'corta77' }),
        signUp({ ...ben, email: 'not-an-email', password: 'corta77' }),
        signUp({ ...ben, scaffold: 'fr' }),
        signUp({ ...ben, scaffold: null }),
        signUp({ email: ben.email, password }),
        signUp({ password, scaffold: 'none' }),
        signUp({ email: ben.email, scaffold: 'none' }),
        signUp({ ...ben, password: 1234567890 }),
        post(path, '{"email":"ben@example.com"'),
        post(path, 'null'),
        post(path, ''),
        { method: 'GET', path, headers: {} },
        signUp(ben),
      ],
    },
  ]
}
