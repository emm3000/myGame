import type { LearnerNextStep, LearnerOverview } from '@mygame/contracts'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { knownLearner } from '@/testing/startFakeApi.testSupport'
import TodayPage from './page'

export const openToday = (): Promise<void> => openSignedIn('/', TodayPage)

export const lessonOf = (number: number): LearnerOverview['lessons'][number] => ({
  id: `lesson-${number}`,
  theme: 'A day in town',
  topic: 'dayToDay',
  isStudied: false,
  isRetained: false,
  words: [],
  enteringWordCount: 5,
})

export const learnerAt = (
  nextStep: LearnerNextStep,
  overrides: Partial<LearnerOverview> = {},
): LearnerOverview => ({
  ...knownLearner,
  lessons: [lessonOf(1), lessonOf(2)],
  nextStep,
  ...overrides,
})

export const caughtUp: LearnerNextStep = { kind: 'caughtUp', reason: 'lessonsDone', text: null }

export const studyLesson = (number: number): LearnerNextStep => ({
  kind: 'lessonToStudy',
  lessonId: `lesson-${number}`,
  text: null,
})
