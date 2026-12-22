import type { KeepGoingFrames, LearnerOverview, Placement, Player } from '@mygame/contracts'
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

export const reviewsDue = (count: number, ...readFirst: string[]): LearnerOverview['nextStep'] => ({
  kind: 'reviews',
  count,
  formats: { recognition: count, recall: 0, sentence: 0 },
  readFirst,
  lessonId: null,
})

export interface FakeApi {
  player: Player | 'signedOut'
  learner: LearnerOverview
  learnerStatus: number
  placement: Placement
  placementStatus: number
  frames: KeepGoingFrames
  framesStatus: number
  startLessonAnswer: (request: unknown) => Response | Promise<Response>
  resendAnswer: () => Response | Promise<Response>
  isStopped: boolean
  readonly asked: string[]
  readonly cookies: string[]
}

const answerOf = (
  api: FakeApi,
  path: string,
  init: RequestInit | undefined,
): Response | Promise<Response> => {
  if (api.player === 'signedOut') {
    return new Response(null, { status: 401 })
  }
  switch (path) {
    case '/auth/session':
      return Response.json(api.player)
    case '/learner':
      return Response.json(api.learner, { status: api.learnerStatus })
    case '/placement':
      return Response.json(api.placement, { status: api.placementStatus })
    case '/frames':
      return Response.json(api.frames, { status: api.framesStatus })
    case '/lessons':
      return api.startLessonAnswer(JSON.parse(String(init?.body)))
    case '/auth/verify-email/resend':
      return api.resendAnswer()
    default:
      return new Response(null, { status: 404 })
  }
}

export const startFakeApi = (start: Partial<FakeApi> = {}): FakeApi => {
  const api: FakeApi = {
    player: knownPlayer,
    learner: knownLearner,
    learnerStatus: 200,
    placement: { kind: 'closed', scores: [] },
    placementStatus: 200,
    frames: { words: [] },
    framesStatus: 200,
    startLessonAnswer: () => Response.json(api.learner),
    resendAnswer: () => new Response(null, { status: 204 }),
    isStopped: false,
    asked: [],
    cookies: [],
    ...start,
  }
  vi.stubGlobal('fetch', async (address: string, init?: RequestInit): Promise<Response> => {
    api.asked.push(address)
    const isFromServer = address.startsWith(apiUrl)
    if (isFromServer) {
      api.cookies.push(new Headers(init?.headers).get('cookie') ?? 'no cookie')
    }
    if (!api.isStopped) {
      return answerOf(api, address.slice(isFromServer ? apiUrl.length : '/api'.length), init)
    }
    if (isFromServer) {
      throw new TypeError('fetch failed')
    }
    return new Response('Internal Server Error', { status: 500 })
  })
  return api
}
