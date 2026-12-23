import { es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { screen, within } from '@testing-library/react'
import { expect, it } from 'vitest'
import { lessonOf } from '@/learner/learnerAt.testSupport'
import { knownLearner, reviewsDue, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { openLearn, secondLessonNext } from './openLearn.testSupport'

const openLearnOf = async (overrides: Partial<LearnerOverview>): Promise<void> => {
  startFakeApi({ learner: secondLessonNext(overrides) })
  await openLearn()
}

const card = (title: string): HTMLElement => screen.getByRole('region', { name: title })

it('counts the reviews due and opens them', async () => {
  await openLearnOf({ nextStep: reviewsDue(1200) })

  const link = within(card('Repasos pendientes: 1\u202f200')).getByRole('link')

  expect(link.textContent).toBe(es.reviewStart())
  expect(link.getAttribute('href')).toBe('/reviews')
})

it('opens the first unread lesson before the reviews, by its number', async () => {
  await openLearnOf({ nextStep: reviewsDue(4, 'lesson-2', 'lesson-1') })

  const link = within(card(es.reviewDue({ count: '4' }))).getByRole('link')

  expect(link.textContent).toBe(
    `${es.lessonsLessonTitle({ number: 2 })} · ${es.lessonsLessonReadWords()}`,
  )
  expect(link.getAttribute('href')).toBe('/learn/lessons/lesson-2')
})

it('is the one way into the reviews once every lesson is studied', async () => {
  await openLearnOf({
    lessons: [lessonOf(1, { isStudied: true })],
    nextStep: reviewsDue(2),
  })

  expect(screen.getAllByRole('link', { name: es.reviewStart() })).toHaveLength(1)
})

it('counts down to the next review while none is due', async () => {
  const nineMinutesLater = new Date(Date.parse(knownLearner.readAt) + 540_000).toISOString()

  await openLearnOf({ nextDueAt: nineMinutesLater })

  const noneDue = within(card(es.reviewNoneDue()))
  expect(noneDue.getByRole('timer').textContent).toBe(`${es.reviewNextReview()}9 min`)
  expect(noneDue.getByRole('timer').dataset.ground).toBe('paper')
  expect(noneDue.queryByRole('link')).toBeNull()
})

it('has no countdown when no review is to come', async () => {
  await openLearnOf({ nextDueAt: null })

  expect(within(card(es.reviewNoneDue())).queryByRole('timer')).toBeNull()
})
