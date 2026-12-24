import type { RouteSittings, ScriptedRequest } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'
const bruno = '00000000-0000-4000-8000-00000000000b'
const instant = '2026-12-09T08:00:00Z'

const seedPlayers: ReadonlyArray<string> = [
  `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'Ana@example.com', 'x', '2026-12-01T08:00:00Z', 'es'), ('${bruno}', 'bruno@example.com', 'x', '2026-12-01T08:00:00Z', 'none')`,
  `INSERT INTO sessions (token_digest, player_id, expires_at) VALUES (encode(sha256('live-session'), 'hex'), '${ana}', '2026-12-10T08:00:00Z')`,
]

type StoredEnd =
  | { readonly kind: 'natural' | 'unclear' }
  | { readonly kind: 'corrected'; readonly correction: string }

const storeAnswer = (reading: string, askedAt: string, end: StoredEnd): string =>
  `INSERT INTO sentence_feedback_requests (id, player_id, word_id, sentence, reading, asked_at, kind, correction, model_id, prompt_id, served_model, prompt_tokens, cached_tokens, completion_tokens) VALUES (gen_random_uuid(), '${bruno}', 'word-1', 'x', '${reading}', '${askedAt}', '${end.kind}', ${end.kind === 'corrected' ? `'${end.correction}'` : 'NULL'}, 'model', 'prompt', 'served', 400, 100, 80)`

const storeFailure = (reading: string, askedAt: string): string =>
  `INSERT INTO sentence_feedback_requests (id, player_id, word_id, sentence, reading, asked_at, failure) VALUES (gen_random_uuid(), '${bruno}', 'word-1', 'x', '${reading}', '${askedAt}', 'TimedOut')`

const countRequests = (playerId: string, count: number, askedAt: string): string =>
  `INSERT INTO sentence_feedback_requests (id, player_id, word_id, sentence, reading, asked_at) SELECT gen_random_uuid(), '${playerId}', 'word-1', 'x', 'x', '${askedAt}' FROM generate_series(1, ${count})`

const naturalAnswer = storeAnswer('this is my home .', '2026-12-01T08:00:00Z', { kind: 'natural' })

const liveCookie = { cookie: 'session=live-session' }
const liveBearer = { authorization: 'Bearer live-session' }
const unknownCookie = { cookie: 'session=no-such-session' }

const post = (body: string, headers: ScriptedRequest['headers'] = liveBearer): ScriptedRequest => ({
  method: 'POST',
  path: '/sentence-feedback',
  headers: { 'content-type': 'application/json', ...headers },
  body,
})

const ask = (
  sentence: string,
  wordId = 'lesson-1-1',
  headers: ScriptedRequest['headers'] = liveBearer,
): ScriptedRequest => post(JSON.stringify({ wordId, sentence }), headers)

const malformedBodies: ReadonlyArray<string> = [
  '{}',
  '{"wordId":"lesson-1-1"}',
  '{"sentence":"I go home."}',
  '{"wordId":"","sentence":"I go home."}',
  '{"wordId":null,"sentence":"I go home."}',
  '{"wordId":1,"sentence":"I go home."}',
  '{"wordId":"lesson-1-1","sentence":null}',
  '{"wordId":"lesson-1-1","sentence":7}',
  '{"wordId":"lesson-1-1","sentence":true}',
  '{"wordId":"lesson-1-1","sentence":["I go home."]}',
  '{"wordId":"lesson-1-1","sentence":"I go home.","language":"en"}',
  '{"WordId":"lesson-1-1","sentence":"I go home."}',
  '{"wordId":"lesson-1-1","sentence":"I go home."',
  '"I go home."',
  'null',
  '[]',
  '',
]

const emoji = '\u{1F600}'

const refusedSentences: ReadonlyArray<string> = [
  '',
  ' \t\n',
  '\u00A0\uFEFF\u2003',
  ' '.repeat(201),
  'a'.repeat(201),
  `${emoji}${'a'.repeat(200)}`,
  'a'.repeat(5_000),
  '1'.repeat(201),
  '\u5BFF'.repeat(201),
  '123 ?!',
  emoji,
  '\u0085',
  'I like \u5BFF\u53F8.',
  'I live in \u041C\u043E\u0441\u043A\u0432\u0430.',
]

export const postSentenceFeedback: RouteSittings = [
  {
    instant,
    seeds: [...seedPlayers, naturalAnswer],
    exchanges: [
      ask('This is my home.', 'lesson-1-1', {}),
      ask('This is my home.', 'lesson-1-1', unknownCookie),
      post('{', {}),
      { method: 'GET', path: '/sentence-feedback', headers: liveBearer },
      { ...ask('This is my home.'), path: '/sentence-feedback/' },
      ...malformedBodies.map((body) => post(body)),
      ...refusedSentences.map((sentence) => ask(sentence)),
      ask('123 ?!', 'word-999'),
      ask('This is my home.', 'word-999'),
      ask('I go home.', 'word-999'),
    ],
  },
  {
    instant,
    seeds: [
      ...seedPlayers,
      naturalAnswer,
      storeFailure('i don \u0027\u0027 t know', '2026-11-30T08:00:00Z'),
      storeAnswer('i don \u0027\u0027 t know', '2026-12-02T08:00:00Z', { kind: 'unclear' }),
      storeAnswer('i study english on monday .', '2026-12-03T08:00:00Z', {
        kind: 'corrected',
        correction: 'I study English on Mondays \u2014 caf\u00E9.',
      }),
      storeAnswer('i study english on monday .', '2026-12-04T08:00:00Z', { kind: 'natural' }),
    ],
    exchanges: [
      ask('This is my home.', 'lesson-1-1', liveCookie),
      ask('  this IS my\u00A0home . ', 'word-32'),
      ask('I don\u2019t know'),
      ask('I study English on Monday.'),
    ],
  },
  {
    instant,
    seeds: [...seedPlayers, storeFailure('i go home .', '2026-12-08T09:00:00Z')],
    exchanges: [
      ask('I go home.'),
      ask('I go home.'),
      ask('I study English on Monday.', 'word-32'),
      ask(`${emoji.repeat(100)}${'a'.repeat(100)}`),
    ],
  },
  {
    instant,
    seeds: [
      ...seedPlayers,
      naturalAnswer,
      countRequests(ana, 1, '2026-12-08T10:00:00.120987Z'),
      countRequests(ana, 19, '2026-12-08T20:00:00Z'),
    ],
    exchanges: [
      ask('I go home.'),
      ask('This is my home.'),
      ask('123 ?!'),
      ask('I go home.', 'word-999'),
      post('{}'),
    ],
  },
  {
    instant,
    seeds: [
      ...seedPlayers,
      countRequests(bruno, 1, '2026-12-08T09:30:00Z'),
      countRequests(bruno, 29, '2026-12-08T21:00:00Z'),
    ],
    exchanges: [ask('I go home.')],
  },
  {
    instant,
    seeds: [
      ...seedPlayers,
      countRequests(bruno, 10, '2026-12-08T09:30:00Z'),
      countRequests(ana, 20, '2026-12-08T11:00:00Z'),
    ],
    exchanges: [ask('I go home.')],
  },
  {
    instant,
    seeds: [
      ...seedPlayers,
      countRequests(ana, 1, '2026-12-08T08:00:00Z'),
      countRequests(ana, 19, '2026-12-08T20:00:00Z'),
    ],
    exchanges: [ask('I go home.'), ask('I go home.')],
  },
  {
    instant,
    seeds: [
      ...seedPlayers,
      countRequests(ana, 1, '2026-12-08T08:00:00.001Z'),
      countRequests(ana, 19, '2026-12-08T20:00:00Z'),
    ],
    exchanges: [ask('I go home.')],
  },
]
