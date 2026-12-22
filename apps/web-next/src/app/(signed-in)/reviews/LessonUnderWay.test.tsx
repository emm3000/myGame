import { es } from '@mygame/catalog'
import { screen, within } from '@testing-library/react'
import { expect, it } from 'vitest'
import { wordsAt } from '@/app/(signed-in)/learn/openLearn.testSupport'
import type { Lesson } from '@/learner/Lesson'
import { lessonOf } from '@/learner/learnerAt.testSupport'
import { knownLearner, nothingDue, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { openReviews, secondsAfterRead, sentenceDue } from './openReviews.testSupport'

const nextDueAt = secondsAfterRead(540)

const openWithLessons = async (
  lessons: Lesson[],
  reviews = { ...nothingDue, nextDueAt },
): Promise<void> => {
  startFakeApi({ learner: { ...knownLearner, lessons }, reviews })
  await openReviews()
}

const lessonShown = (number: number): HTMLElement | null =>
  screen.queryByRole('region', { name: es.lessonsLessonTitle({ number }) })

const retained = lessonOf(1, { isRetained: true, words: wordsAt('retained', 'retained') })
const started = lessonOf(2, { words: wordsAt('recognize', 'recall') })
const notStarted = lessonOf(3, { words: wordsAt('notStarted') })

it('shows how far the first lesson not learned yet has come', async () => {
  await openWithLessons([retained, started, lessonOf(3, { words: wordsAt('recall') })])

  const region = screen.getByRole('region', { name: es.lessonsLessonTitle({ number: 2 }) })
  expect(
    within(region)
      .getAllByRole('definition')
      .map((count) => count.textContent),
  ).toEqual([
    es.lessonsPathCount({ count: 2, total: 2 }),
    es.lessonsPathCount({ count: 1, total: 2 }),
    es.lessonsPathCount({ count: 0, total: 2 }),
    es.lessonsPathCount({ count: 0, total: 2 }),
  ])
  expect(lessonShown(3)).toBeNull()
})

it('skips a learned lesson even when a word of it slipped back', async () => {
  await openWithLessons([{ ...retained, words: wordsAt('recall', 'retained') }, started])

  expect(lessonShown(1)).toBeNull()
  expect(lessonShown(2)).not.toBeNull()
})

it('is not drawn once every started lesson is learned', async () => {
  await openWithLessons([retained, notStarted])

  expect(screen.getByText(es.reviewNothingDue())).toBeDefined()
  expect(screen.queryByRole('term')).toBeNull()
})

it('is not drawn when only sentences are left', async () => {
  await openWithLessons([started], { ...nothingDue, due: [sentenceDue], nextDueAt })

  expect(screen.getByText(es.reviewSentencesOnPhone())).toBeDefined()
  expect(lessonShown(2)).toBeNull()
})
