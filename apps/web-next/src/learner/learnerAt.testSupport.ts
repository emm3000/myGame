import type { LearnerNextStep, LearnerOverview } from '@mygame/contracts'
import { knownLearner } from '@/testing/startFakeApi.testSupport'
import type { Lesson } from './Lesson'

export const lessonOf = (number: number, overrides: Partial<Lesson> = {}): Lesson => ({
  id: `lesson-${number}`,
  theme: `Theme ${number}`,
  topic: 'dayToDay',
  isStudied: false,
  isRetained: false,
  words: [],
  enteringWordCount: 5,
  ...overrides,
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
