import type {
  ApiError,
  KeepGoingFrames,
  LearnerOverview,
  OpenText,
  Placement,
  Player,
  ReviewAnswer,
  ReviewHint,
  Reviews,
} from '@mygame/contracts'
import { vi } from 'vitest'
import { apiUrl } from '@/api/apiUrl'

export const knownPlayer: Player = {
  id: '4f7c1c2e-8a4b-4d1e-9f3a-2b6c8d0e1f2a',
  email: 'aldonza@example.com',
  emailVerified: true,
  scaffold: 'es',
  scaffoldVersion: 0,
  chromePhase: 'scaffold',
}

export const knownLearner: LearnerOverview = {
  lessons: [],
  texts: [],
  bandLines: [],
  learning: { retainedWords: null },
  stableWordCount: 0,
  retainedWordCount: 0,
  nextStep: { kind: 'caughtUp', reason: 'lessonsDone', text: null },
  chromePhase: 'scaffold',
  scaffold: 'es',
  scaffoldVersion: 0,
  nextDueAt: null,
  readAt: '2026-11-10T09:00:00.000Z',
}

export const knownText: OpenText = {
  id: 'text-1',
  title: 'A New Course',
  sentences: [[{ text: 'I start today.', support: null }]],
}

export const nothingDue: Reviews = {
  due: [],
  readFirst: [],
  nextDueAt: null,
  readAt: knownLearner.readAt,
}

export const wrongAnswer: ReviewAnswer = {
  verdict: {
    kind: 'wrong',
    word: 'schedule',
    gloss: 'horario',
    dueAt: '2026-11-10T09:10:00.000Z',
    stableWordCount: 0,
    retainedWordCount: 0,
  },
}

export const knownHint: ReviewHint = { words: [{ firstLetter: 's', letterCount: 8 }] }

export const reviewsDue = (count: number, ...readFirst: string[]): LearnerOverview['nextStep'] => ({
  kind: 'reviews',
  count,
  formats: { recognition: count, recall: 0, sentence: 0 },
  readFirst,
  lessonId: null,
})

export interface FakeApi {
  player: Player | 'signedOut'
  sessionStatus: number
  learner: LearnerOverview
  learnerStatus: number
  placement: Placement
  placementStatus: number
  frames: KeepGoingFrames
  framesStatus: number
  text: OpenText
  textStatus: number
  reviews: Reviews
  reviewsStatus: number
  startLessonAnswer: (request: unknown) => Response | Promise<Response>
  resendAnswer: () => Response | Promise<Response>
  beginPlacementAnswer: () => Response | Promise<Response>
  skipPlacementAnswer: () => Response | Promise<Response>
  answerPlacementAnswer: (request: unknown) => Response | Promise<Response>
  answerReviewAnswer: (request: unknown) => Response | Promise<Response>
  reviewHintAnswer: () => Response | Promise<Response>
  changeScaffoldAnswer: (request: unknown) => Response | Promise<Response>
  signOutAnswer: () => Response | Promise<Response>
  signInAnswer: (request: unknown) => Response | Promise<Response>
  signUpAnswer: (request: unknown) => Response | Promise<Response>
  forgotPasswordAnswer: (request: unknown) => Response | Promise<Response>
  resetPasswordAnswer: (request: unknown) => Response | Promise<Response>
  verifyEmailAnswer: (request: unknown) => Response | Promise<Response>
  isStopped: boolean
  readonly asked: string[]
  readonly methods: string[]
  readonly cookies: string[]
}

const signedInAnswerOf = (
  api: FakeApi,
  method: string,
  path: string,
  request: unknown,
): Response | Promise<Response> => {
  if (api.player === 'signedOut') {
    return new Response(null, { status: 401 })
  }
  if (/^\/reviews\/[^/]+\/answer$/.test(path)) {
    return api.answerReviewAnswer(request)
  }
  if (/^\/reviews\/[^/]+\/hint$/.test(path)) {
    return api.reviewHintAnswer()
  }
  switch (path) {
    case '/auth/session':
      return Response.json(api.player, { status: api.sessionStatus })
    case '/learner':
      return Response.json(api.learner, { status: api.learnerStatus })
    case '/placement':
      return method === 'POST'
        ? api.beginPlacementAnswer()
        : Response.json(api.placement, { status: api.placementStatus })
    case '/placement/skip':
      return api.skipPlacementAnswer()
    case '/placement/answers':
      return api.answerPlacementAnswer(request)
    case '/frames':
      return Response.json(api.frames, { status: api.framesStatus })
    case `/texts/${api.text.id}`:
      return Response.json(api.text, { status: api.textStatus })
    case '/reviews':
      return Response.json(api.reviews, { status: api.reviewsStatus })
    case '/lessons':
      return api.startLessonAnswer(request)
    case '/player/scaffold':
      return api.changeScaffoldAnswer(request)
    case '/auth/sign-out':
      return api.signOutAnswer()
    case '/auth/verify-email/resend':
      return api.resendAnswer()
    default:
      return new Response(null, { status: 404 })
  }
}

const answerOf = (
  api: FakeApi,
  method: string,
  path: string,
  request: unknown,
): Response | Promise<Response> => {
  switch (path) {
    case '/auth/sign-in':
      return api.signInAnswer(request)
    case '/auth/sign-up':
      return api.signUpAnswer(request)
    case '/auth/forgot-password':
      return api.forgotPasswordAnswer(request)
    case '/auth/reset-password':
      return api.resetPasswordAnswer(request)
    case '/auth/verify-email':
      return api.verifyEmailAnswer(request)
    default:
      return signedInAnswerOf(api, method, path, request)
  }
}

export const refusedWith = (refusal: ApiError, status = 400): Response =>
  Response.json(refusal, { status })

export const startFakeApi = (start: Partial<FakeApi> = {}): FakeApi => {
  const api: FakeApi = {
    player: knownPlayer,
    sessionStatus: 200,
    learner: knownLearner,
    learnerStatus: 200,
    placement: { kind: 'closed', scores: [] },
    placementStatus: 200,
    frames: { words: [] },
    framesStatus: 200,
    text: knownText,
    textStatus: 200,
    reviews: nothingDue,
    reviewsStatus: 200,
    startLessonAnswer: () => Response.json(api.learner),
    resendAnswer: () => new Response(null, { status: 204 }),
    beginPlacementAnswer: () => Response.json(api.placement),
    skipPlacementAnswer: () => Response.json(api.placement),
    answerPlacementAnswer: () => Response.json(api.placement),
    answerReviewAnswer: () => Response.json(wrongAnswer),
    reviewHintAnswer: () => Response.json(knownHint),
    changeScaffoldAnswer: () => Response.json(api.player),
    signOutAnswer: () => new Response(null, { status: 204 }),
    signInAnswer: () => Response.json(knownPlayer),
    signUpAnswer: () => Response.json(knownPlayer, { status: 201 }),
    forgotPasswordAnswer: () => new Response(null, { status: 204 }),
    resetPasswordAnswer: () => new Response(null, { status: 204 }),
    verifyEmailAnswer: () => new Response(null, { status: 204 }),
    isStopped: false,
    asked: [],
    methods: [],
    cookies: [],
    ...start,
  }
  vi.stubGlobal('fetch', async (address: string, init?: RequestInit): Promise<Response> => {
    const method = init?.method ?? 'GET'
    api.asked.push(address)
    api.methods.push(method)
    const isFromServer = address.startsWith(apiUrl)
    if (isFromServer) {
      api.cookies.push(new Headers(init?.headers).get('cookie') ?? 'no cookie')
    }
    if (!api.isStopped) {
      const path = address.slice(isFromServer ? apiUrl.length : '/api'.length)
      const request = init?.body === undefined ? undefined : JSON.parse(String(init.body))
      return answerOf(api, method, path, request)
    }
    if (isFromServer) {
      throw new TypeError('fetch failed')
    }
    return new Response('Internal Server Error', { status: 500 })
  })
  return api
}
