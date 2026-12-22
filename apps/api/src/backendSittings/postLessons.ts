import type { RouteSittings, ScriptedRequest } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'
const instant = '2026-12-09T08:00:00Z'
const instantBetweenSeconds = '2026-12-09T08:00:00.120Z'

const seedAna: ReadonlyArray<string> = [
  `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'Ana@example.com', 'x', '2026-12-01T08:00:00Z', 'es')`,
  `INSERT INTO sessions (token_digest, player_id, expires_at) VALUES (encode(sha256('live-session'), 'hex'), '${ana}', '2026-12-10T08:00:00Z')`,
]

const enterCard = (wordId: string): string =>
  `INSERT INTO cards (player_id, word_id, state, step, entered_at) VALUES ('${ana}', '${wordId}', 'learning', 0, '2026-12-02T08:00:00Z')`

const placeOutOfBandTwo: ReadonlyArray<string> = [
  `INSERT INTO placements (player_id, kind, decided_at) VALUES ('${ana}', 'taken', '2026-12-02T08:00:00Z')`,
  `INSERT INTO placement_scores (player_id, band, score, taken_at) VALUES ('${ana}', 2, 30, '2026-12-02T08:10:00Z')`,
]

const liveCookie = { cookie: 'session=live-session' }
const liveBearer = { authorization: 'Bearer live-session' }
const unknownCookie = { cookie: 'session=no-such-session' }

const sendBody = (
  body: string,
  headers: ScriptedRequest['headers'] = liveBearer,
): ScriptedRequest => ({
  method: 'POST',
  path: '/lessons',
  headers: { 'content-type': 'application/json', ...headers },
  body,
})

const startLesson = (lessonId: string, headers?: ScriptedRequest['headers']): ScriptedRequest =>
  sendBody(JSON.stringify({ lessonId }), headers)

const readLearner: ScriptedRequest = { method: 'GET', path: '/learner', headers: liveBearer }

export const postLessons: RouteSittings = [
  {
    instant,
    seeds: seedAna,
    exchanges: [
      startLesson('lesson-3', {}),
      startLesson('lesson-3', unknownCookie),
      sendBody('{"lessonId":1}', {}),
      sendBody('{"lessonId":1}'),
      sendBody('{"lessonId":null}'),
      sendBody('{"lessonId":""}'),
      sendBody('{"lessonId":"lesson-3","band":1}'),
      sendBody('{}'),
      sendBody('null'),
      sendBody('"lesson-3"'),
      sendBody('{'),
      sendBody(''),
      startLesson('lesson-999'),
      startLesson(' '),
      { method: 'GET', path: '/lessons', headers: liveBearer },
      { ...startLesson('lesson-3'), path: '/lessons/' },
      readLearner,
    ],
  },
  {
    instant: instantBetweenSeconds,
    seeds: seedAna,
    exchanges: [
      startLesson('lesson-1', liveCookie),
      startLesson('lesson-3'),
      startLesson('lesson-3'),
      startLesson('lesson-2'),
      startLesson('lesson-4'),
      startLesson('lesson-5'),
      readLearner,
    ],
  },
  {
    instant,
    seeds: [...seedAna, enterCard('word-38'), enterCard('word-60')],
    exchanges: [startLesson('lesson-3'), startLesson('lesson-3'), readLearner],
  },
  {
    instant,
    seeds: [...seedAna, ...placeOutOfBandTwo],
    exchanges: [startLesson('lesson-2'), startLesson('lesson-3'), startLesson('lesson-2')],
  },
]
