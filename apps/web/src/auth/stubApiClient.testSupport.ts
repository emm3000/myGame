import type { LearnerOverview, Player } from '@mygame/contracts'
import type { ApiClient } from '../api/apiClient'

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

export const stubApiClient = (overrides: Partial<ApiClient> = {}): ApiClient => ({
  signUp: async () => ({ ok: true, value: knownPlayer }),
  signIn: async () => ({ ok: true, value: knownPlayer }),
  signOut: async () => ({ ok: true, value: undefined }),
  currentPlayer: async () => undefined,
  changeScaffold: async (scaffold) => ({ ok: true, value: { ...knownPlayer, scaffold } }),
  learner: async () => ({ ok: true, value: knownLearner }),
  text: async () => ({ ok: true, value: { kind: 'notOpen' } }),
  keepGoingFrames: async () => ({ ok: true, value: { words: [] } }),
  startLesson: async () => ({ ok: true, value: knownLearner }),
  reviews: async () => ({
    ok: true,
    value: { due: [], readFirst: [], nextDueAt: null, readAt: '2026-09-22T12:00:00.000Z' },
  }),
  reviewHint: async () => ({ ok: true, value: { words: [{ firstLetter: 's', letterCount: 6 }] } }),
  answerReview: async () => ({ ok: true, value: { verdict: { kind: 'nearMiss' } } }),
  placement: async () => ({ ok: true, value: { kind: 'closed', scores: [] } }),
  beginPlacement: async () => ({ ok: true, value: { kind: 'closed', scores: [] } }),
  skipPlacement: async () => ({ ok: true, value: { kind: 'closed', scores: [] } }),
  answerPlacement: async () => ({ ok: true, value: { kind: 'closed', scores: [] } }),
  verifyEmail: async () => undefined,
  resendVerification: async () => undefined,
  forgotPassword: async () => undefined,
  resetPassword: async () => undefined,
  ...overrides,
})
