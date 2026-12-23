import { type SignUpRequest, SignUpRequestSchema } from '@mygame/contracts'
import type { Refusal } from '@/api/sendApi'

const { email: emailSchema, password: passwordSchema } = SignUpRequestSchema.shape

export function mistakesOf({ email, password }: SignUpRequest): ReadonlyArray<Refusal> {
  const mistakes: Refusal[] = []
  if (!emailSchema.safeParse(email).success) {
    mistakes.push({ kind: 'MalformedEmail' })
  }
  if (!passwordSchema.safeParse(password).success) {
    mistakes.push({ kind: 'WeakPassword' })
  }
  return mistakes
}
