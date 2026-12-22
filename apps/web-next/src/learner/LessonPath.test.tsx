import { en, es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { act, screen, within } from '@testing-library/react'
import { expect, it } from 'vitest'
import {
  lessonRow,
  openLearn,
  secondLessonNext,
  wordsAt,
} from '@/app/(signed-in)/learn/openLearn.testSupport'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import type { Lesson } from './Lesson'
import { lessonOf } from './learnerAt.testSupport'

const learnerWithStudied = (
  words: Lesson['words'],
  overrides: Partial<LearnerOverview> = {},
): LearnerOverview =>
  secondLessonNext({ lessons: [lessonOf(1, { isStudied: true, words })], ...overrides })

const path = (): ReadonlyArray<string> => {
  const row = within(lessonRow(1))
  const counts = row.getAllByRole('definition')
  return row
    .getAllByRole('term')
    .map((step, index) => `${step.textContent} ${counts[index]?.textContent}`)
}

const pathOf = (
  total: number,
  studied: number,
  read: number,
  reviewed: number,
  learned: number,
): ReadonlyArray<string> => [
  `${es.lessonsPathStudied()} ${es.lessonsPathCount({ count: studied, total })}`,
  `${es.lessonsPathRead()} ${es.lessonsPathCount({ count: read, total })}`,
  `${es.lessonsPathReviewed()} ${es.lessonsPathCount({ count: reviewed, total })}`,
  `${es.lessonsPathLearned()} ${es.lessonsPathCount({ count: learned, total })}`,
]

it('counts the words that reached each step', async () => {
  const words = wordsAt('recognize', 'recall', 'hold', 'hold', 'retained')
  startFakeApi({ learner: learnerWithStudied(words) })

  await openLearn()

  expect(path()).toEqual(pathOf(5, 5, 4, 3, 1))
})

it('leaves a word not started out of the count', async () => {
  const words = wordsAt('notStarted', 'recall', 'hold', 'hold', 'retained')
  startFakeApi({ learner: learnerWithStudied(words) })

  await openLearn()

  expect(path()).toEqual(pathOf(4, 4, 4, 3, 1))
})

it('is full once every word is learned', async () => {
  startFakeApi({ learner: learnerWithStudied(wordsAt('retained', 'retained')) })

  await openLearn()

  expect(path()).toEqual(pathOf(2, 2, 2, 2, 2))
})

it('moves a word back after a wrong answer', async () => {
  const api = startFakeApi({ learner: learnerWithStudied(wordsAt('hold', 'hold')) })
  await openLearn()
  api.learner = learnerWithStudied(wordsAt('recall', 'hold'))

  await act(async () => fakeRouter.refresh())

  expect(path()).toEqual(pathOf(2, 2, 2, 1, 0))
})

it('is not drawn while no word is started', async () => {
  startFakeApi({ learner: learnerWithStudied(wordsAt('notStarted')) })

  await openLearn()

  expect(within(lessonRow(1)).queryByRole('term')).toBeNull()
})

const wordsForADay = [en, es].map((catalog) => catalog.statusTomorrow({ time: '' }).trim())

const anyDateOrDaysAway = new RegExp(
  `(?<!\\p{L})(?:day|día|${wordsForADay.join('|')})|\\d:\\d|\\/\\d`,
  'iu',
)

it('shows no date and no days away', async () => {
  const oneDayLater = new Date(Date.parse(knownLearner.readAt) + 86_400_000).toISOString()
  const words = wordsAt('recognize', 'recall')
  startFakeApi({ learner: learnerWithStudied(words, { nextDueAt: oneDayLater }) })

  await openLearn()

  expect(path()).toHaveLength(4)
  expect(lessonRow(1).textContent).not.toMatch(anyDateOrDaysAway)
})

it('names its steps in English over Spanish in the both phase', async () => {
  startFakeApi({ learner: learnerWithStudied(wordsAt('recall'), { chromePhase: 'both' }) })

  await openLearn()

  const [firstStep] = screen.getAllByRole('term')
  expect(firstStep?.textContent).toBe(`${en.lessonsPathStudied()} ${es.lessonsPathStudied()}`)
})
