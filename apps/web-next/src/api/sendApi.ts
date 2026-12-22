import {
  type ApiError,
  ApiErrorSchema,
  type ForgotPasswordRequest,
  type PlacementAnswers,
  type ResetPasswordRequest,
  type ReviewAnswer,
  type ReviewAnswerRequest,
  ReviewAnswerSchema,
  type ReviewHint,
  ReviewHintSchema,
  type Scaffold,
  type ScaffoldChange,
  type SignInRequest,
  type SignUpRequest,
  type StartLessonRequest,
  type VerifyEmailRequest,
} from '@mygame/contracts'

export type Refusal = ApiError | { readonly kind: 'Unexpected' }

type Refused = { readonly kind: 'refused'; readonly refusal: Refusal }

export type SendOutcome = { readonly kind: 'accepted' } | Refused

export type SendOutcomeWith<Answer> =
  | { readonly kind: 'accepted'; readonly answer: Answer }
  | Refused

type SendBody =
  | SignInRequest
  | SignUpRequest
  | ForgotPasswordRequest
  | ResetPasswordRequest
  | VerifyEmailRequest
  | StartLessonRequest
  | PlacementAnswers
  | ReviewAnswerRequest
  | ScaffoldChange

const unexpected: Refused = { kind: 'refused', refusal: { kind: 'Unexpected' } }

const ask = (method: 'POST' | 'PUT', path: string, body?: SendBody): Promise<Response> =>
  fetch(`/api${path}`, {
    method,
    headers: { 'content-type': 'application/json' },
    body: JSON.stringify(body),
  })

async function readRefusal(response: Response): Promise<Refused> {
  return { kind: 'refused', refusal: ApiErrorSchema.parse(await response.json()) }
}

async function send(method: 'POST' | 'PUT', path: string, body?: SendBody): Promise<SendOutcome> {
  try {
    const response = await ask(method, path, body)
    return response.ok ? { kind: 'accepted' } : await readRefusal(response)
  } catch {
    return unexpected
  }
}

const post = (path: string, body?: SendBody): Promise<SendOutcome> => send('POST', path, body)

interface AnswerSchema<Answer> {
  readonly parse: (body: unknown) => Answer
}

async function postForAnswer<Answer>(
  path: string,
  schema: AnswerSchema<Answer>,
  body?: SendBody,
): Promise<SendOutcomeWith<Answer>> {
  try {
    const response = await ask('POST', path, body)
    return response.ok
      ? { kind: 'accepted', answer: schema.parse(await response.json()) }
      : await readRefusal(response)
  } catch {
    return unexpected
  }
}

export const signIn = (request: SignInRequest): Promise<SendOutcome> =>
  post('/auth/sign-in', request)

export const signUp = (request: SignUpRequest): Promise<SendOutcome> =>
  post('/auth/sign-up', request)

export const forgotPassword = (request: ForgotPasswordRequest): Promise<SendOutcome> =>
  post('/auth/forgot-password', request)

export const resetPassword = (request: ResetPasswordRequest): Promise<SendOutcome> =>
  post('/auth/reset-password', request)

export const verifyEmail = (request: VerifyEmailRequest): Promise<SendOutcome> =>
  post('/auth/verify-email', request)

export const startLesson = (lessonId: string): Promise<SendOutcome> => {
  const request: StartLessonRequest = { lessonId }
  return post('/lessons', request)
}

export const resendVerification = (): Promise<SendOutcome> => post('/auth/verify-email/resend')

export const beginPlacement = (): Promise<SendOutcome> => post('/placement')

export const skipPlacement = (): Promise<SendOutcome> => post('/placement/skip')

export const answerPlacement = (answers: PlacementAnswers): Promise<SendOutcome> =>
  post('/placement/answers', answers)

export const answerReview = (
  wordId: string,
  answer: ReviewAnswerRequest,
): Promise<SendOutcomeWith<ReviewAnswer>> =>
  postForAnswer(`/reviews/${encodeURIComponent(wordId)}/answer`, ReviewAnswerSchema, answer)

export const askForHint = (wordId: string): Promise<SendOutcomeWith<ReviewHint>> =>
  postForAnswer(`/reviews/${encodeURIComponent(wordId)}/hint`, ReviewHintSchema)

export const changeScaffold = (scaffold: Scaffold): Promise<SendOutcome> => {
  const change: ScaffoldChange = { scaffold }
  return send('PUT', '/player/scaffold', change)
}

export async function signOut(): Promise<SendOutcome> {
  try {
    const response = await ask('POST', '/auth/sign-out')
    const isSignedOut = response.ok || response.status === 401
    return isSignedOut ? { kind: 'accepted' } : unexpected
  } catch {
    return unexpected
  }
}
