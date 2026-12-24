import type { RouteSittings, ScriptedRequest } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'
const anasPassword = 'piedra-y-oro'
const anasHash =
  '$argon2id$v=19$m=19456,t=2,p=1$igs/obOdRxoxIilmCZkuGQ$BF1OosV40zQOCTUnd2d1YUD64az8XoMFtkYN31Cxm6c'

export const signInSittings = (path: string): RouteSittings => {
  const signInWith = (body: string): ScriptedRequest => ({
    method: 'POST',
    path,
    headers: { 'content-type': 'application/json' },
    body,
  })
  const signIn = (request: Readonly<Record<string, unknown>>): ScriptedRequest =>
    signInWith(JSON.stringify(request))

  return [
    {
      instant: '2026-12-20T08:00:00Z',
      seeds: [
        `INSERT INTO players (id, email, password_hash, created_at, scaffold, scaffold_version) VALUES ('${ana}', 'Ana@example.com', '${anasHash}', '2026-12-01T08:00:00Z', 'es', 2)`,
      ],
      exchanges: [
        signIn({ email: 'aNA@EXAMPLE.com', password: anasPassword, remember: true }),
        signIn({ email: 'ana@example.com', password: 'lana-y-hierro' }),
        signIn({ email: 'nobody@example.com', password: anasPassword }),
        signIn({ email: 'not-an-email', password: anasPassword }),
        signIn({ email: 'ana@localhost', password: anasPassword }),
        signIn({ email: ' ana@example.com', password: anasPassword }),
        signIn({ email: 'ana@example.com\n', password: anasPassword }),
        signIn({ email: 'ana@example.com', password: '' }),
        signIn({ email: 'ana@example.com', password: 5 }),
        signIn({ email: 'ana@example.com' }),
        signIn({ password: anasPassword }),
        signInWith(`{"email":"ana@example.com","password":"${anasPassword}"`),
        signInWith('null'),
        signInWith(''),
        { method: 'GET', path, headers: {} },
        signIn({ email: 'ana@example.com', password: anasPassword }),
      ],
    },
  ]
}
