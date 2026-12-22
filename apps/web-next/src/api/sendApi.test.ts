import { expect, it } from 'vitest'
import { type FakeApi, refusedWith, startFakeApi } from '@/testing/startFakeApi.testSupport'
import {
  forgotPassword,
  resetPassword,
  type SendOutcome,
  signIn,
  signUp,
  verifyEmail,
} from './sendApi'

const account = { email: 'aldonza@example.com', password: 'piedra-y-lodo' }

const reset = { token: 'link-token', password: 'piedra-y-lodo' }

type AnswerName = keyof FakeApi & `${string}Answer`

const sends: ReadonlyArray<[string, AnswerName, object, () => Promise<SendOutcome>]> = [
  ['/api/auth/sign-in', 'signInAnswer', account, () => signIn(account)],
  [
    '/api/auth/sign-up',
    'signUpAnswer',
    { ...account, scaffold: 'es' },
    () => signUp({ ...account, scaffold: 'es' }),
  ],
  [
    '/api/auth/forgot-password',
    'forgotPasswordAnswer',
    { email: account.email },
    () => forgotPassword({ email: account.email }),
  ],
  ['/api/auth/reset-password', 'resetPasswordAnswer', reset, () => resetPassword(reset)],
  [
    '/api/auth/verify-email',
    'verifyEmailAnswer',
    { token: 'link-token' },
    () => verifyEmail({ token: 'link-token' }),
  ],
]

it.each(sends)('sends %s with everything in its body', async (address, answer, body, send) => {
  const bodies: unknown[] = []
  const api = startFakeApi({
    [answer]: (request: unknown) => {
      bodies.push(request)
      return new Response(null, { status: 204 })
    },
  })

  expect(await send()).toEqual({ kind: 'accepted' })
  expect(api.asked).toEqual([address])
  expect(bodies).toEqual([body])
})

it.each(sends)('hands over why %s was refused', async (_, answer, _body, send) => {
  startFakeApi({ [answer]: () => refusedWith({ kind: 'TokenInvalid' }) })

  expect(await send()).toEqual({ kind: 'refused', refusal: { kind: 'TokenInvalid' } })
})
