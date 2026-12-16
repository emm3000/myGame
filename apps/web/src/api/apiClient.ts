import {
  type ApiError,
  type ApiErrorKind,
  ApiErrorSchema,
  type ForgotPasswordRequest,
  type KeepGoingFrames,
  KeepGoingFramesSchema,
  type LearnerOverview,
  LearnerOverviewSchema,
  type OpenText,
  OpenTextSchema,
  type Placement,
  type PlacementAnswers,
  PlacementSchema,
  type Player,
  PlayerSchema,
  type ResetPasswordRequest,
  type ReviewAnswer,
  type ReviewAnswerRequest,
  ReviewAnswerSchema,
  type ReviewHint,
  ReviewHintSchema,
  type Reviews,
  ReviewsSchema,
  type Scaffold,
  type ScaffoldChange,
  type SignInRequest,
  type SignUpRequest,
  type StartLessonRequest,
  type VerifyEmailRequest,
} from '@mygame/contracts'
import type { ZodType } from 'zod'

export type ApiRefusal = ApiErrorKind | 'Unexpected'

export type ApiOutcome<T> =
  | { readonly ok: true; readonly value: T }
  | { readonly ok: false; readonly refusal: ApiRefusal; readonly error?: ApiError | undefined }

interface SignedOutRead {
  readonly ok: false
  readonly refusal: 'SignedOut'
}

export interface ApiClient {
  signUp(request: SignUpRequest): Promise<ApiOutcome<Player>>
  signIn(request: SignInRequest): Promise<ApiOutcome<Player>>
  signOut(): Promise<ApiOutcome<undefined>>
  currentPlayer(): Promise<Player | 'unreachable' | undefined>
  changeScaffold(scaffold: Scaffold): Promise<ApiOutcome<Player>>
  learner(): Promise<ApiOutcome<LearnerOverview> | SignedOutRead>
  text(textId: string): Promise<ApiOutcome<TextRead>>
  keepGoingFrames(): Promise<ApiOutcome<KeepGoingFrames>>
  startLesson(lessonId: string): Promise<ApiOutcome<LearnerOverview>>
  reviews(): Promise<ApiOutcome<Reviews>>
  reviewHint(wordId: string): Promise<ApiOutcome<ReviewHint>>
  answerReview(answer: AnsweredReview): Promise<ApiOutcome<ReviewAnswer>>
  placement(): Promise<ApiOutcome<Placement>>
  beginPlacement(): Promise<ApiOutcome<Placement>>
  skipPlacement(): Promise<ApiOutcome<Placement>>
  answerPlacement(answers: PlacementAnswers): Promise<ApiOutcome<Placement>>
  verifyEmail(token: string): Promise<ApiRefusal | undefined>
  resendVerification(): Promise<ApiRefusal | undefined>
  forgotPassword(email: string): Promise<ApiRefusal | undefined>
  resetPassword(request: ResetPasswordRequest): Promise<ApiRefusal | undefined>
}

export type TextRead =
  | { readonly kind: 'open'; readonly text: OpenText }
  | { readonly kind: 'notOpen' }

export interface AnsweredReview {
  readonly wordId: string
  readonly answer: string
}

const unexpected: ApiOutcome<never> = { ok: false, refusal: 'Unexpected' }

const refusalOf = async (response: Response): Promise<ApiOutcome<never>> => {
  const parsed = ApiErrorSchema.safeParse(await response.json().catch(() => undefined))
  return parsed.success ? { ok: false, refusal: parsed.data.kind, error: parsed.data } : unexpected
}

const refusalKindOf = async (response: Response): Promise<ApiRefusal> => {
  const outcome = await refusalOf(response)
  return outcome.ok ? 'Unexpected' : outcome.refusal
}

const bodyOf = async <T>(response: Response, schema: ZodType<T>): Promise<ApiOutcome<T>> => {
  if (!response.ok) {
    return refusalOf(response)
  }
  const parsed = schema.safeParse(await response.json().catch(() => undefined))
  return parsed.success ? { ok: true, value: parsed.data } : unexpected
}

const refusalOrNothing = async (
  response: Response | undefined,
): Promise<ApiRefusal | undefined> => {
  if (response === undefined) {
    return 'Unexpected'
  }
  return response.ok ? undefined : refusalKindOf(response)
}

const notOpen: ApiOutcome<TextRead> = { ok: true, value: { kind: 'notOpen' } }

const textReadOf = async (response: Response): Promise<ApiOutcome<TextRead>> => {
  if (response.status === 404) {
    return notOpen
  }
  const outcome = await bodyOf(response, OpenTextSchema)
  return outcome.ok ? { ok: true, value: { kind: 'open', text: outcome.value } } : outcome
}

const learnerReadOf = async (
  response: Response,
): Promise<ApiOutcome<LearnerOverview> | SignedOutRead> =>
  response.status === 401
    ? { ok: false, refusal: 'SignedOut' }
    : bodyOf(response, LearnerOverviewSchema)

const playerOf = (response: Response): Promise<ApiOutcome<Player>> => bodyOf(response, PlayerSchema)

export const createApiClient = (baseUrl: string): ApiClient => {
  const send = (path: string, init: RequestInit): Promise<Response | undefined> =>
    fetch(`${baseUrl}${path}`, { credentials: 'same-origin', ...init }).catch(() => undefined)

  const postJson = (path: string, body: unknown): Promise<Response | undefined> =>
    send(path, {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify(body),
    })

  return {
    signUp: async (request) => {
      const response = await postJson('/auth/sign-up', request)
      return response === undefined ? unexpected : playerOf(response)
    },
    signIn: async (request) => {
      const response = await postJson('/auth/sign-in', request)
      return response === undefined ? unexpected : playerOf(response)
    },
    signOut: async () => {
      const response = await send('/auth/sign-out', { method: 'POST' })
      if (response === undefined) {
        return unexpected
      }
      return response.ok || response.status === 401 ? { ok: true, value: undefined } : unexpected
    },
    currentPlayer: async () => {
      const response = await send('/auth/session', { method: 'GET' })
      if (response === undefined) {
        return 'unreachable'
      }
      if (response.status === 401) {
        return undefined
      }
      const outcome = await playerOf(response)
      return outcome.ok ? outcome.value : 'unreachable'
    },
    changeScaffold: async (scaffold) => {
      const request: ScaffoldChange = { scaffold }
      const response = await send('/player/scaffold', {
        method: 'PUT',
        headers: { 'content-type': 'application/json' },
        body: JSON.stringify(request),
      })
      return response === undefined ? unexpected : playerOf(response)
    },
    learner: async () => {
      const response = await send('/learner', { method: 'GET' })
      return response === undefined ? unexpected : learnerReadOf(response)
    },
    text: async (textId) => {
      const response = await send(`/texts/${encodeURIComponent(textId)}`, { method: 'GET' })
      return response === undefined ? unexpected : textReadOf(response)
    },
    keepGoingFrames: async () => {
      const response = await send('/frames', { method: 'GET' })
      return response === undefined ? unexpected : bodyOf(response, KeepGoingFramesSchema)
    },
    startLesson: async (lessonId) => {
      const request: StartLessonRequest = { lessonId }
      const response = await postJson('/lessons', request)
      return response === undefined ? unexpected : bodyOf(response, LearnerOverviewSchema)
    },
    reviews: async () => {
      const response = await send('/reviews', { method: 'GET' })
      return response === undefined ? unexpected : bodyOf(response, ReviewsSchema)
    },
    reviewHint: async (wordId) => {
      const response = await send(`/reviews/${encodeURIComponent(wordId)}/hint`, {
        method: 'POST',
      })
      return response === undefined ? unexpected : bodyOf(response, ReviewHintSchema)
    },
    answerReview: async ({ wordId, answer }) => {
      const request: ReviewAnswerRequest = { answer }
      const response = await postJson(`/reviews/${encodeURIComponent(wordId)}/answer`, request)
      return response === undefined ? unexpected : bodyOf(response, ReviewAnswerSchema)
    },
    placement: async () => {
      const response = await send('/placement', { method: 'GET' })
      return response === undefined ? unexpected : bodyOf(response, PlacementSchema)
    },
    beginPlacement: async () => {
      const response = await send('/placement', { method: 'POST' })
      return response === undefined ? unexpected : bodyOf(response, PlacementSchema)
    },
    skipPlacement: async () => {
      const response = await send('/placement/skip', { method: 'POST' })
      return response === undefined ? unexpected : bodyOf(response, PlacementSchema)
    },
    answerPlacement: async (answers) => {
      const response = await postJson('/placement/answers', answers)
      return response === undefined ? unexpected : bodyOf(response, PlacementSchema)
    },
    verifyEmail: async (token) => {
      const request: VerifyEmailRequest = { token }
      return refusalOrNothing(await postJson('/auth/verify-email', request))
    },
    resendVerification: async () =>
      refusalOrNothing(await send('/auth/verify-email/resend', { method: 'POST' })),
    forgotPassword: async (email) => {
      const request: ForgotPasswordRequest = { email }
      return refusalOrNothing(await postJson('/auth/forgot-password', request))
    },
    resetPassword: async (request) =>
      refusalOrNothing(await postJson('/auth/reset-password', request)),
  }
}
