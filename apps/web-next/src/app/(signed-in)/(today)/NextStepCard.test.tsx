import { en, es } from '@mygame/catalog'
import type { LearnerNextStep, LearnerOverview } from '@mygame/contracts'
import { screen, within } from '@testing-library/react'
import { expect, it } from 'vitest'
import type { CopyLanguage } from '@/copy/playerCopyOf'
import { caughtUp, learnerAt, lessonOf, studyLesson } from '@/learner/learnerAt.testSupport'
import { knownLearner, reviewsDue, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { openToday } from './openToday.testSupport'

const openTodayOf = async (learner: LearnerOverview): Promise<void> => {
  startFakeApi({ learner })
  await openToday()
}

const card = (title = es.todayStartHere()): HTMLElement =>
  screen.getByRole('region', { name: title })

const mainActions = (): ReadonlyArray<HTMLElement> =>
  [...screen.queryAllByRole('button'), ...screen.queryAllByRole('link')].filter(
    (control) => control.dataset.tone === 'go',
  )

it('offers to study the lesson by its number', async () => {
  await openTodayOf(learnerAt(studyLesson(2)))

  expect(within(card()).getByText(es.lessonsLessonTitle({ number: 2 }))).toBeDefined()
  expect(
    within(card()).getByRole('button', { name: es.lessonsLessonStudy({ number: 2 }) }),
  ).toBeDefined()
})

it.each([
  [1, 'Repasos pendientes: 1'],
  [3, 'Repasos pendientes: 3'],
  [1200, 'Repasos pendientes: 1 200'],
])('counts the reviews due: %i', async (count, line) => {
  await openTodayOf(learnerAt(reviewsDue(count)))

  expect(within(card()).getByText(line)).toBeDefined()
})

it('opens the reviews when no lesson is unread', async () => {
  await openTodayOf(learnerAt(reviewsDue(5)))

  const link = within(card()).getByRole('link', { name: es.reviewStart() })

  expect(link.getAttribute('href')).toBe('/reviews')
})

it('opens the first unread lesson before the reviews', async () => {
  await openTodayOf(learnerAt(reviewsDue(5, 'lesson-2', 'lesson-1')))

  const link = within(card()).getByRole('link', { name: es.lessonsLessonReadWords() })

  expect(link.getAttribute('href')).toBe('/learn/lessons/lesson-2')
  expect(screen.queryByRole('link', { name: es.reviewStart() })).toBeNull()
})

it.each<[string, LearnerNextStep, string]>([
  ['the reviews', reviewsDue(3), es.reviewStart()],
  ['an unread lesson', reviewsDue(3, 'lesson-1'), es.lessonsLessonReadWords()],
  ['a lesson to study', studyLesson(1), es.lessonsLessonStudy({ number: 1 })],
])('holds the one main action of Today at %s', async (_step, nextStep, label) => {
  await openTodayOf(learnerAt(nextStep))

  expect(mainActions().map(({ textContent }) => textContent)).toEqual([label])
  expect(card().contains(mainActions()[0] ?? null)).toBe(true)
})

it('is paper while there is something to do', async () => {
  await openTodayOf(learnerAt(reviewsDue(3)))

  expect(card().dataset.hue).toBeUndefined()
})

it('is a peach block with a seal and no control while caught up', async () => {
  await openTodayOf(learnerAt(caughtUp))

  expect(within(card()).getByText(es.reviewNoneDue())).toBeDefined()
  expect(card().dataset.hue).toBe('peach')
  expect(card().querySelector('[data-icon="seal"]')).not.toBeNull()
  expect(within(card()).queryByRole('link')).toBeNull()
  expect(within(card()).queryByRole('button')).toBeNull()
})

it('counts down to the next review on the block while caught up', async () => {
  const nineMinutesLater = new Date(Date.parse(knownLearner.readAt) + 540_000).toISOString()

  await openTodayOf(learnerAt(caughtUp, { nextDueAt: nineMinutesLater }))

  expect(within(card()).getByRole('timer').textContent).toBe(`${es.reviewNextReview()}9 min`)
  expect(within(card()).getByRole('timer').dataset.ground).toBe('block')
})

it('has no countdown when no review is to come', async () => {
  await openTodayOf(learnerAt(caughtUp, { nextDueAt: null }))

  expect(within(card()).getByText(es.reviewNoneDue())).toBeDefined()
  expect(screen.queryByRole('timer')).toBeNull()
})

const withLessonStudied: Partial<LearnerOverview> = {
  lessons: [{ ...lessonOf(1), isStudied: true }],
}

it('is titled What is next once the player has studied a lesson', async () => {
  await openTodayOf(learnerAt(reviewsDue(3), withLessonStudied))

  expect(card(es.todayNextTitle())).toBeDefined()
})

const bothLanguages: CopyLanguage = { scaffold: 'es', chromePhase: 'both' }

it('is written in English over Spanish in the both phase', async () => {
  await openTodayOf(learnerAt(caughtUp, { ...bothLanguages, ...withLessonStudied }))

  const both = card(`${en.todayNextTitle()} ${es.todayNextTitle()}`)

  expect(within(both).getByText(en.reviewNoneDue()).lang).toBe('en')
  expect(within(both).getByText(es.reviewNoneDue()).lang).toBe('es')
})

it('keeps Start here in Spanish in the English phase', async () => {
  await openTodayOf(learnerAt(caughtUp, { scaffold: 'es', chromePhase: 'english' }))

  expect(card(es.todayStartHere())).toBeDefined()
})
