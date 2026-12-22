import { type ApiError, ApiErrorSchema, type StartLessonRequest } from '@mygame/contracts'

export type Refusal = ApiError | { readonly kind: 'Unexpected' }

export type SendOutcome =
  | { readonly kind: 'accepted' }
  | { readonly kind: 'refused'; readonly refusal: Refusal }

async function post(path: string, body?: StartLessonRequest): Promise<SendOutcome> {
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

export const startLesson = (lessonId: string): Promise<SendOutcome> =>
  post('/lessons', { lessonId })

export const resendVerification = (): Promise<SendOutcome> => post('/auth/verify-email/resend')
