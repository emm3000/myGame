import { es } from '@mygame/catalog'
import type { LearnerOverview, ReviewVerdict } from '@mygame/contracts'
import { render, screen, within } from '@testing-library/react'
import type { ReactElement } from 'react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { shownLinesHolding } from '@/copy/lineDrawnAlone.testSupport'
import { CheckIcon } from '@/design-system/icons/CheckIcon'
import { CrossIcon } from '@/design-system/icons/CrossIcon'
import { lessonOf } from '@/learner/learnerAt.testSupport'
import { knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import {
  answersOnce,
  openReviews,
  recallDue,
  reviewsOf,
  right,
  typeAndCheck,
  wrong,
} from './openReviews.testSupport'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownLearner.readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const answerWith = async (
  verdict: ReviewVerdict,
  learner: Partial<LearnerOverview> = {},
): Promise<void> => {
  const api = startFakeApi({
    learner: { ...knownLearner, ...learner },
    reviews: reviewsOf(recallDue),
  })
  await openReviews()
  answersOnce(api, verdict)
  await typeAndCheck('house')
}

const rightVerdict = (): HTMLElement => screen.getByRole('region', { name: es.reviewCorrect() })
const wrongVerdict = (): HTMLElement => screen.getByRole('region', { name: es.reviewWrong() })

const linesOf = (verdict: HTMLElement): ReadonlyArray<string | null> =>
  [...verdict.querySelectorAll('p')].map((line) => line.textContent)

const drawingOf = (icon: ReactElement): string | undefined => {
  const { container, unmount } = render(icon)
  const drawing = container.querySelector('svg')?.innerHTML
  unmount()
  return drawing
}

const drawingIn = (verdict: HTMLElement): string | undefined =>
  verdict.querySelector('svg')?.innerHTML

const learningLessonOne: ReviewVerdict = {
  ...right,
  retainedLesson: { lessonId: 'lesson-1', words: ['home', 'school'] },
}

it('says a right answer with words and a check, and nothing more', async () => {
  await answerWith(right)

  expect(linesOf(rightVerdict())).toEqual([es.reviewCorrect()])
  expect(drawingIn(rightVerdict())).toBe(drawingOf(<CheckIcon sizeClass="size-icon" />))
})

it('shows the right answer beside the given one after a wrong answer', async () => {
  await answerWith(wrong)

  expect(linesOf(wrongVerdict())).toEqual([
    es.reviewWrong(),
    `${es.reviewYourAnswer()} house`,
    `${es.reviewRightAnswer()} school`,
    es.reviewComesBack(),
  ])
  expect(drawingIn(wrongVerdict())).toBe(drawingOf(<CrossIcon sizeClass="size-icon" />))
})

it('marks both answers of a recall as English', async () => {
  await answerWith(wrong)

  const verdict = within(wrongVerdict())
  expect(verdict.getByText('house').getAttribute('lang')).toBe('en')
  expect(verdict.getByText('school').getAttribute('lang')).toBe('en')
})

it('takes the focus when it is drawn', async () => {
  await answerWith(right)

  expect(document.activeElement).toBe(rightVerdict())
})

it('names the lesson a right answer finished, and its words', async () => {
  await answerWith(learningLessonOne, { lessons: [lessonOf(1)] })

  expect(linesOf(rightVerdict())).toEqual([
    es.reviewCorrect(),
    `${es.reviewLessonRetained({ number: 1 })} home, school`,
  ])
  expect(screen.getByText('home, school').getAttribute('lang')).toBe('en')
})

it('names a finished lesson by its words alone when the learner has no such lesson', async () => {
  await answerWith(learningLessonOne, { lessons: [] })

  expect(linesOf(rightVerdict())).toEqual([
    es.reviewCorrect(),
    `${es.reviewThisLessonRetained()} home, school`,
  ])
})

it('names the finished lesson in Spanish in the English phase', async () => {
  await answerWith(learningLessonOne, { lessons: [lessonOf(1)], chromePhase: 'english' })

  expect(shownLinesHolding(es.reviewLessonRetained({ number: 1 }), 'es')).toHaveLength(1)
})
