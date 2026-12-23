import type { PlacementAnswers } from '@mygame/contracts'
import { expect, it, vi } from 'vitest'
import {
  type FakeApi,
  knownHint,
  refusedWith,
  startFakeApi,
  wrongReply,
} from '@/testing/startFakeApi.testSupport'
import {
  answerPlacement,
  answerReview,
  askForHint,
  beginPlacement,
  changeScaffold,
  forgotPassword,
  resetPassword,
  type SendOutcome,
  signIn,
  signOut,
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

const unexpected: SendOutcome = { kind: 'refused', refusal: { kind: 'Unexpected' } }

it('posts the answer of a review once', async () => {
  const bodies: unknown[] = []
  const api = startFakeApi({
    answerReviewAnswer: (request) => {
      bodies.push(request)
      return Response.json(wrongReply)
    },
  })

  await answerReview('word-1', { answer: 'horario' })

  expect(api.asked).toEqual(['/api/reviews/word-1/answer'])
  expect(api.methods).toEqual(['POST'])
  expect(bodies).toEqual([{ answer: 'horario' }])
})

it('hands over the verdict of an answered review', async () => {
  startFakeApi()

  const outcome = await answerReview('word-1', { answer: 'horario' })

  expect(outcome).toEqual({ kind: 'accepted', reply: wrongReply })
})

it('posts once for a hint', async () => {
  const api = startFakeApi()

  await askForHint('word-1')

  expect(api.asked).toEqual(['/api/reviews/word-1/hint'])
  expect(api.methods).toEqual(['POST'])
})

it('hands over the letters of a hint', async () => {
  startFakeApi()

  expect(await askForHint('word-1')).toEqual({ kind: 'accepted', reply: knownHint })
})

const reviewSends: ReadonlyArray<[string, () => Promise<SendOutcome>]> = [
  ['answer', () => answerReview('word-1', { answer: 'horario' })],
  ['hint', () => askForHint('word-1')],
]

it.each(reviewSends)('is refused when what the api sends is not the %s', async (_, send) => {
  const answerSomethingElse = (): Response => Response.json({ words: 'schedule' })
  startFakeApi({ answerReviewAnswer: answerSomethingElse, reviewHintAnswer: answerSomethingElse })

  expect(await send()).toEqual(unexpected)
})

it.each(reviewSends)('hands over why the %s was refused', async (_, send) => {
  const refuse = (): Response => refusedWith({ kind: 'ReviewNotDue' }, 409)
  startFakeApi({ answerReviewAnswer: refuse, reviewHintAnswer: refuse })

  expect(await send()).toEqual({ kind: 'refused', refusal: { kind: 'ReviewNotDue' } })
})

it('keeps the id of a word with a slash inside its own part of the address', async () => {
  const api = startFakeApi()

  await answerReview('../learner', { answer: 'horario' })
  await askForHint('../learner')

  expect(api.asked).toEqual(['/api/reviews/..%2Flearner/answer', '/api/reviews/..%2Flearner/hint'])
})

it('puts the help language once', async () => {
  const bodies: unknown[] = []
  const api = startFakeApi({
    changeScaffoldAnswer: (request) => {
      bodies.push(request)
      return Response.json(api.player)
    },
  })

  expect(await changeScaffold('none')).toEqual({ kind: 'accepted' })
  expect(api.asked).toEqual(['/api/player/scaffold'])
  expect(api.methods).toEqual(['PUT'])
  expect(bodies).toEqual([{ scaffold: 'none' }])
})

it('signs out', async () => {
  const api = startFakeApi()

  expect(await signOut()).toEqual({ kind: 'accepted' })
  expect(api.asked).toEqual(['/api/auth/sign-out'])
  expect(api.methods).toEqual(['POST'])
})

it('takes a session already closed as signed out', async () => {
  startFakeApi({ player: 'signedOut' })

  expect(await signOut()).toEqual({ kind: 'accepted' })
})

it('does not sign out when the api fails', async () => {
  startFakeApi({ signOutAnswer: () => new Response(null, { status: 500 }) })

  expect(await signOut()).toEqual(unexpected)
})

it('does not sign out with no network', async () => {
  vi.stubGlobal('fetch', () => Promise.reject(new TypeError('Failed to fetch')))

  expect(await signOut()).toEqual(unexpected)
})
