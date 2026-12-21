import type { RouteSittings, ScriptedRequest } from '#recordSittings'

const ana = '00000000-0000-4000-8000-00000000000a'
const instant = '2026-12-09T08:00:00Z'

const seedAna: ReadonlyArray<string> = [
  `INSERT INTO players (id, email, password_hash, created_at, scaffold) VALUES ('${ana}', 'Ana@example.com', 'x', '2026-12-01T08:00:00Z', 'es')`,
  `INSERT INTO sessions (token_digest, player_id, expires_at) VALUES (encode(sha256('live-session'), 'hex'), '${ana}', '2026-12-10T08:00:00Z')`,
]

const takeOneWord: ReadonlyArray<string> = [
  `INSERT INTO placements (player_id, kind, decided_at) VALUES ('${ana}', 'taken', '2026-12-02T08:00:00Z')`,
  `INSERT INTO placement_words (player_id, band, position, word_id) VALUES ('${ana}', 1, 1, 'word-1')`,
]

const rightChoiceIds: ReadonlyArray<string> = [
  '5656d7ff',
  '77869f78',
  '716ca5e6',
  '59dcf17e',
  '86986266',
  'ecdd751a',
  '5b57d97c',
  '2e656396',
  'b5bb7359',
  '9d74cbf2',
  'd3a0a9f9',
  'e2cfdcce',
  '1dd37cdd',
  '73676488',
  'd16fb01b',
  '36158875',
  '6f1eb249',
  '5280d1b3',
  '579fd64b',
  '329999dd',
  'e20a7f2a',
  '32850471',
  'bf14aeae',
  '8fdad65d',
  '9fe88f58',
  'ecf5875a',
  '0eba8e63',
  'e7b77544',
  '5fe62b8d',
  '99252fa2',
]

type Answer = { readonly wordId: string; readonly choiceId: string }

const right: ReadonlyArray<Answer> = rightChoiceIds.map((choiceId, index) => ({
  wordId: `word-${index + 1}`,
  choiceId,
}))

const [rightOne] = right
const wrongOne: Answer = { wordId: 'word-1', choiceId: '03aa9215' }
const wrongTwo: Answer = { wordId: 'word-2', choiceId: '05042a28' }

const liveCookie = { cookie: 'session=live-session' }
const liveBearer = { authorization: 'Bearer live-session' }

const post = (body: string, headers: ScriptedRequest['headers'] = liveBearer): ScriptedRequest => ({
  method: 'POST',
  path: '/placement/answers',
  headers: { 'content-type': 'application/json', ...headers },
  body,
})

const answer = (band: number, answers: ReadonlyArray<Answer>): ScriptedRequest =>
  post(JSON.stringify({ band, answers }))

const oneRight = JSON.stringify([rightOne])
const answerBandAs = (band: string): ScriptedRequest =>
  post(`{"band":${band},"answers":${oneRight}}`)
const answerWith = (answers: string): ScriptedRequest => post(`{"band":1,"answers":${answers}}`)

const begin: ScriptedRequest = { method: 'POST', path: '/placement', headers: liveCookie }
const readPlacement: ScriptedRequest = { method: 'GET', path: '/placement', headers: liveCookie }

const malformed: ReadonlyArray<ScriptedRequest> = [
  ...['1e400', '"NaN"', '1.5', '"1"', '"1.0"', '""', '4', '0', '-1', 'null', 'true', '[1]'].map(
    answerBandAs,
  ),
  ...['null', '[]', '{}', '""', '[null]', `[${oneRight}]`].map(answerWith),
  answerWith(JSON.stringify([...right, rightOne])),
  ...[
    '{"wordId":"","choiceId":"5656d7ff"}',
    '{"wordId":"word-1","choiceId":""}',
    '{"wordId":"word-1"}',
    '{"choiceId":"5656d7ff"}',
    '{"wordId":1,"choiceId":"5656d7ff"}',
    '{"wordId":"word-1","choiceId":"5656d7ff","right":true}',
  ].map((only) => answerWith(`[${only}]`)),
  post(`{"answers":${oneRight}}`),
  post('{"band":1}'),
  post(`{"band":1,"answers":${oneRight},"score":30}`),
  post(`{"band":1,"answers":${oneRight}`),
  post('null'),
  post(''),
]

export const postPlacementAnswers: RouteSittings = [
  {
    instant,
    seeds: seedAna,
    exchanges: [
      post('{', {}),
      post('{', { cookie: 'session=no-such-session' }),
      answer(1, right),
      begin,
      answer(1, [wrongOne, ...right.slice(1)]),
      readPlacement,
      answer(1, right),
      answer(3, right),
    ],
  },
  {
    instant,
    seeds: seedAna,
    exchanges: [
      begin,
      answer(1, [wrongOne, wrongTwo, ...right.slice(2)]),
      readPlacement,
      answer(2, right),
    ],
  },
  {
    instant,
    seeds: seedAna,
    exchanges: [
      begin,
      answer(1, right.slice(1)),
      answer(1, [...right.slice(1), ...right.slice(1, 2)]),
      answer(1, [{ wordId: 'word-1', choiceId: 'word-1' }, ...right.slice(1)]),
      answer(2, right.slice(1)),
      readPlacement,
    ],
  },
  {
    instant,
    seeds: [...seedAna, ...takeOneWord],
    exchanges: [answerBandAs('1.5'), readPlacement, answerBandAs('1.0'), readPlacement],
  },
  {
    instant,
    seeds: seedAna,
    exchanges: [...malformed, answerBandAs('1')],
  },
]
