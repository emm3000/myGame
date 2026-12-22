import {
  type ApiError,
  ApiErrorSchema,
  type ForgotPasswordRequest,
  type PlacementAnswers,
  type ResetPasswordRequest,
  type SignInRequest,
  type SignUpRequest,
  type StartLessonRequest,
  type VerifyEmailRequest,
} from '@mygame/contracts'

export type Refusal = ApiError | { readonly kind: 'Unexpected' }

export type SendOutcome =
  | { readonly kind: 'accepted' }
  | { readonly kind: 'refused'; readonly refusal: Refusal }

type SendBody =
  | SignInRequest
  | SignUpRequest
  | ForgotPasswordRequest
  | ResetPasswordRequest
  | VerifyEmailRequest
  | StartLessonRequest
  | PlacementAnswers

async function post(path: string, body?: SendBody): Promise<SendOutcome> {
  try {
    const response = await fetch(`/api${path}`, {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify(body),
    })
    if (response.ok) {
      return { kind: 'accepted' }
    }
    return { kind: 'refused', refusal: ApiErrorSchema.parse(await response.json()) }
  } catch {
    return { kind: 'refused', refusal: { kind: 'Unexpected' } }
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
