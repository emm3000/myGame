import { es } from '@mygame/catalog'
import type { DueReview, Reviews } from '@mygame/contracts'
import { screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { lessonOf } from '@/learner/learnerAt.testSupport'
import { type FakeApi, knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import {
  chooseAndCheck,
  comeBackAfterASecond,
  farmDue,
  graded,
  homeDue,
  openReviews,
  press,
  reviewsOf,
  right,
  roadDue,
} from './openReviews.testSupport'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownLearner.readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const roadOfLessonTwo: DueReview = { ...roadDue, lessonId: 'lesson-2' }

const openWith = async (reviews: Partial<Reviews>): Promise<FakeApi> => {
  const api = startFakeApi({
    learner: { ...knownLearner, lessons: [lessonOf(1), lessonOf(2)] },
    reviews: { ...reviewsOf(), ...reviews },
  })
  await openReviews()
  return api
}

const answerHomeThenRead = async (api: FakeApi, reviews: Partial<Reviews>): Promise<void> => {
  api.answerReviewAnswer = () => {
    api.reviews = { ...reviewsOf(), ...reviews }
    return graded(right)
  }
  await chooseAndCheck('hogar')
  await press(es.reviewNext())
}

const linkToWords = (): HTMLElement | null =>
  screen.queryByRole('link', { name: es.lessonsLessonReadWords() })

it('sends the player to the words of a lesson started during the reviews', async () => {
  const api = await openWith({ due: [homeDue] })

  await answerHomeThenRead(api, { due: [roadOfLessonTwo], readFirst: ['lesson-2'] })

  expect(screen.getByRole('region', { name: es.reviewLessonReady({ number: 2 }) })).toBeDefined()
  expect(linkToWords()?.getAttribute('href')).toBe('/learn/lessons/lesson-2')
  expect(screen.queryByRole('radio')).toBeNull()
})

it('never sends back a player who read the words before the reviews', async () => {
  await openWith({ due: [roadOfLessonTwo], readFirst: ['lesson-2'] })

  expect(screen.getByRole('region', { name: 'road' })).toBeDefined()
  expect(linkToWords()).toBeNull()
})

it('sends nobody back to the words when the reviews could not be read on opening', async () => {
  const api = startFakeApi({
    learner: { ...knownLearner, lessons: [lessonOf(1), lessonOf(2)] },
    reviews: { ...reviewsOf(roadOfLessonTwo), readFirst: ['lesson-2'] },
  })
  api.reviewsStatus = 500
  await openReviews()
  api.reviewsStatus = 200

  await comeBackAfterASecond()

  expect(screen.getByRole('region', { name: 'road' })).toBeDefined()
  expect(linkToWords()).toBeNull()
})

it('comes after the cards due before it', async () => {
  const api = await openWith({ due: [homeDue, farmDue] })

  await answerHomeThenRead(api, { due: [farmDue, roadOfLessonTwo], readFirst: ['lesson-2'] })

  expect(screen.getByRole('region', { name: 'farm' })).toBeDefined()
  expect(linkToWords()).toBeNull()
})

it('stays when the player comes back to the tab', async () => {
  const api = await openWith({ due: [homeDue] })
  await answerHomeThenRead(api, { due: [roadOfLessonTwo], readFirst: ['lesson-2'] })

  await comeBackAfterASecond()

  expect(linkToWords()).not.toBeNull()
})
