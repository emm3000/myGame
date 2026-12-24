import type { RouteSittings, ScriptedRequest } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'
const instant = '2026-12-09T08:00:00Z'

const seedAna = (scaffold: 'es' | 'none'): ReadonlyArray<string> => [
  `INSERT INTO players (id, email, password_hash, created_at, scaffold, scaffold_version) VALUES ('${ana}', 'Ana@example.com', 'x', '2026-12-01T08:00:00Z', '${scaffold}', 2)`,
  `INSERT INTO sessions (token_digest, player_id, expires_at) VALUES (encode(sha256('live-session'), 'hex'), '${ana}', '2026-12-10T08:00:00Z')`,
]

const verifyAna = `UPDATE players SET email_verified_at = '2026-12-02T08:00:00Z'`

const holdCardOf = (wordId: string): string =>
  `INSERT INTO cards (player_id, word_id, state, step, entered_at) VALUES ('${ana}', '${wordId}', 'learning', 0, '2026-12-02T08:00:00Z')`

const retainChromeLesson = `INSERT INTO retained_lessons (player_id, lesson_id, retained_at) VALUES ('${ana}', 'lesson-1', '2026-12-08T08:00:00Z')`

const askSession = (
  method: 'GET' | 'HEAD' | 'POST',
  headers: ScriptedRequest['headers'],
): ScriptedRequest => ({ method, path: '/auth/session', headers })

const liveCookie = { cookie: 'session=live-session' }
const liveBearer = { authorization: 'Bearer live-session' }
const unknownCookie = { cookie: 'session=no-such-session' }

const readAfter = (...seeds: ReadonlyArray<string>): RouteSittings[0] => ({
  instant,
  seeds,
  exchanges: [askSession('GET', liveBearer)],
})

export const getAuthSession: RouteSittings = [
  {
    instant,
    seeds: seedAna('es'),
    exchanges: [
      askSession('GET', liveCookie),
      askSession('GET', liveBearer),
      askSession('HEAD', liveCookie),
      askSession('HEAD', liveBearer),
      askSession('GET', {}),
      askSession('HEAD', {}),
      askSession('GET', unknownCookie),
      askSession('HEAD', unknownCookie),
      askSession('POST', liveCookie),
      askSession('POST', {}),
    ],
  },
  readAfter(...seedAna('none')),
  readAfter(...seedAna('es'), verifyAna),
  readAfter(...seedAna('es'), holdCardOf('lesson-2-1')),
  readAfter(...seedAna('es'), holdCardOf('lesson-1-1')),
  readAfter(...seedAna('es'), holdCardOf('lesson-1-1'), retainChromeLesson),
  readAfter(...seedAna('es'), retainChromeLesson),
]
