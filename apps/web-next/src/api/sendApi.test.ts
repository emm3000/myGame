import type { PlacementAnswers } from '@mygame/contracts'
import { expect, it } from 'vitest'
import { type FakeApi, refusedWith, startFakeApi } from '@/testing/startFakeApi.testSupport'
import {
  answerPlacement,
  beginPlacement,
  forgotPassword,
  resetPassword,
  type SendOutcome,
  signIn,
  signUp,
  skipPlacement,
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

const bandAnswers: PlacementAnswers = {
  band: 1,
  answers: [{ wordId: 'word-1', choiceId: 'choice-2' }],
}

const placementSends: ReadonlyArray<[string, () => Promise<SendOutcome>]> = [
  ['/api/placement', beginPlacement],
  ['/api/placement/skip', skipPlacement],
  ['/api/placement/answers', () => answerPlacement(bandAnswers)],
]

it.each(placementSends)('posts once to %s', async (address, send) => {
  const api = startFakeApi()

  expect(await send()).toEqual({ kind: 'accepted' })
  expect(api.asked).toEqual([address])
  expect(api.methods).toEqual(['POST'])
})

it('sends the answers of a band in the body', async () => {
  const bodies: unknown[] = []
  startFakeApi({
    answerPlacementAnswer: (request) => {
      bodies.push(request)
      return new Response(null, { status: 204 })
    },
  })

  await answerPlacement(bandAnswers)

  expect(bodies).toEqual([bandAnswers])
})

it.each(placementSends)('is refused when %s answers 409 and no reason', async (_address, send) => {
  const refuse = (): Response => new Response(null, { status: 409 })
  startFakeApi({
    beginPlacementAnswer: refuse,
    skipPlacementAnswer: refuse,
    answerPlacementAnswer: refuse,
  })

  expect(await send()).toEqual({ kind: 'refused', refusal: { kind: 'Unexpected' } })
})
