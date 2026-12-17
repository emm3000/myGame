export type Caller = 'ana' | 'signedOut'

export type Exchange = {
  readonly operation: string
  readonly caller: Caller
  readonly params?: Readonly<Record<string, string>>
  readonly seed?: string
  readonly body?: unknown
  readonly status: number
}

export const exchanges: ReadonlyArray<Exchange> = [
  { operation: 'GET /health', caller: 'signedOut', status: 200 },
  {
    operation: 'POST /auth/sign-up',
    caller: 'signedOut',
    body: { email: 'carla@example.com', password: 'hierro-y-lana', scaffold: 'es' },
    status: 201,
  },
  {
    operation: 'POST /auth/sign-up',
    caller: 'signedOut',
    body: { email: 'dario@example.com', password: 'corta', scaffold: 'es' },
    status: 400,
  },
  {
    operation: 'POST /auth/sign-up',
    caller: 'signedOut',
    body: { email: 'carla@example.com', password: 'hierro-y-lana', scaffold: 'es' },
    status: 409,
  },
  {
    operation: 'POST /auth/sign-in',
    caller: 'signedOut',
    body: { email: 'carla@example.com', password: 'hierro-y-lana' },
    status: 200,
  },
  {
    operation: 'POST /auth/sign-in',
    caller: 'signedOut',
    body: { email: 'carla@example.com', password: 'otra-clave-distinta' },
    status: 401,
  },
  {
    operation: 'POST /auth/sign-in/native',
    caller: 'signedOut',
    body: { email: 'carla@example.com', password: 'hierro-y-lana' },
    status: 200,
  },
  {
    operation: 'POST /auth/sign-in/native',
    caller: 'signedOut',
    body: { email: 'carla@example.com', password: 'otra-clave-distinta' },
    status: 401,
  },
  { operation: 'GET /auth/session', caller: 'ana', status: 200 },
  { operation: 'GET /auth/session', caller: 'signedOut', status: 401 },
  {
    operation: 'POST /auth/verify-email',
    caller: 'signedOut',
    body: { token: 'no-such-token' },
    status: 400,
  },
  { operation: 'POST /auth/verify-email/resend', caller: 'ana', status: 503 },
  { operation: 'POST /auth/verify-email/resend', caller: 'signedOut', status: 401 },
  {
    operation: 'POST /auth/forgot-password',
    caller: 'signedOut',
    body: { email: 'ana@example.com' },
    status: 202,
  },
  { operation: 'POST /auth/forgot-password', caller: 'signedOut', body: {}, status: 400 },
  {
    operation: 'POST /auth/reset-password',
    caller: 'signedOut',
    body: { token: 'no-such-token', password: 'hierro-y-lana' },
    status: 400,
  },
  {
    operation: 'POST /auth/reset-password',
    caller: 'signedOut',
    body: { token: 'no-such-token', password: 'corta' },
    status: 400,
  },
  { operation: 'GET /learner', caller: 'ana', status: 200 },
  { operation: 'POST /lessons', caller: 'signedOut', body: { lessonId: 'lesson-3' }, status: 401 },
  { operation: 'POST /lessons', caller: 'ana', body: {}, status: 400 },
  { operation: 'POST /lessons', caller: 'ana', body: { lessonId: 'lesson-999' }, status: 404 },
  { operation: 'POST /lessons', caller: 'ana', body: { lessonId: 'lesson-3' }, status: 200 },
  { operation: 'POST /lessons', caller: 'ana', body: { lessonId: 'lesson-3' }, status: 409 },
  {
    operation: 'GET /texts/{textId}',
    caller: 'signedOut',
    params: { textId: 'text-1' },
    status: 401,
  },
  { operation: 'GET /texts/{textId}', caller: 'ana', params: { textId: 'text-1' }, status: 404 },
  { operation: 'GET /frames', caller: 'signedOut', status: 401 },
  { operation: 'GET /frames', caller: 'ana', status: 200 },
  { operation: 'GET /reviews', caller: 'ana', status: 200 },
  {
    operation: 'POST /reviews/{wordId}/hint',
    caller: 'ana',
    params: { wordId: 'lesson-1-1' },
    status: 409,
  },
  {
    operation: 'POST /reviews/{wordId}/answer',
    caller: 'ana',
    params: { wordId: 'lesson-1-1' },
    body: { answer: 'home' },
    status: 409,
  },
  {
    operation: 'POST /reviews/{wordId}/answer',
    caller: 'ana',
    params: { wordId: 'lesson-1-1' },
    body: { answer: 'home', rating: 'good' },
    status: 400,
  },
  {
    operation: 'POST /reviews/{wordId}/grade',
    caller: 'signedOut',
    params: { wordId: 'lesson-1-1' },
    body: { grade: 'close' },
    status: 401,
  },
  {
    operation: 'POST /reviews/{wordId}/grade',
    caller: 'ana',
    params: { wordId: 'lesson-1-1' },
    body: { grade: 'good' },
    status: 400,
  },
  {
    operation: 'POST /reviews/{wordId}/grade',
    caller: 'ana',
    params: { wordId: 'lesson-1-1' },
    body: { grade: 'close' },
    status: 409,
  },
  {
    operation: 'GET /reviews',
    caller: 'ana',
    seed: "INSERT INTO cards (player_id, word_id, state, stability, difficulty, last_review_at, last_rating, entered_at) SELECT id, 'lesson-1-1', 'review', 10.971, 2.1043, '2026-09-11T08:00:00Z', 'good', '2026-09-09T08:00:00Z' FROM players WHERE email = 'ana@example.com'",
    status: 200,
  },
  {
    operation: 'POST /reviews/{wordId}/answer',
    caller: 'ana',
    params: { wordId: 'lesson-1-1' },
    body: { answer: 'This is my house.' },
    status: 200,
  },
  { operation: 'GET /reviews', caller: 'ana', status: 200 },
  {
    operation: 'POST /reviews/{wordId}/grade',
    caller: 'ana',
    params: { wordId: 'lesson-1-1' },
    body: { grade: 'close' },
    status: 200,
  },
  {
    operation: 'PUT /player/scaffold',
    caller: 'signedOut',
    body: { scaffold: 'none' },
    status: 401,
  },
  { operation: 'PUT /player/scaffold', caller: 'ana', body: { scaffold: 'fr' }, status: 400 },
  { operation: 'PUT /player/scaffold', caller: 'ana', body: { scaffold: 'es' }, status: 200 },
  {
    operation: 'GET /texts/{textId}',
    caller: 'ana',
    seed: "INSERT INTO cards (player_id, word_id, state, stability, difficulty, last_review_at, last_rating, entered_at) SELECT id, word_id, 'review', 3, 5, '2026-09-21T08:00:00Z', 'good', '2026-09-21T07:00:00Z' FROM players, unnest(ARRAY(SELECT 'lesson-' || n || '-1' FROM generate_series(1, 16) n) || ARRAY(SELECT 'word-' || n FROM generate_series(1, 2000) n)) word_id WHERE email = 'ana@example.com' ON CONFLICT DO NOTHING",
    params: { textId: 'text-1' },
    status: 200,
  },
  {
    operation: 'POST /auth/sign-up/native',
    caller: 'signedOut',
    body: { email: 'elena@example.com', password: 'hierro-y-lana', scaffold: 'es' },
    status: 201,
  },
  {
    operation: 'POST /auth/sign-up/native',
    caller: 'signedOut',
    body: { email: 'dario@example.com', password: 'corta', scaffold: 'es' },
    status: 400,
  },
  {
    operation: 'POST /auth/sign-up/native',
    caller: 'signedOut',
    body: { email: 'elena@example.com', password: 'hierro-y-lana', scaffold: 'es' },
    status: 409,
  },
  { operation: 'POST /auth/sign-out', caller: 'ana', status: 204 },
  { operation: 'POST /auth/sign-out', caller: 'signedOut', status: 401 },
]
