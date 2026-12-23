import { en, es } from '@mygame/catalog'
import type { DueReview, LearnerOverview } from '@mygame/contracts'
import { fireEvent, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { type FakeApi, knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import {
  chooseAndCheck,
  graded,
  homeDue,
  openReviews,
  recognitionOf,
  reviewsOf,
  sentTo,
  settle,
  wrong,
} from './openReviews.testSupport'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownLearner.readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const openWith = async (
  due: DueReview = homeDue,
  learner: Partial<LearnerOverview> = {},
): Promise<FakeApi> => {
  const api = startFakeApi({
    learner: { ...knownLearner, ...learner },
    reviews: reviewsOf(due),
  })
  await openReviews()
  return api
}

const withoutSpanish: Partial<LearnerOverview> = { scaffold: 'none', chromePhase: 'english' }

const homeInEnglish = recognitionOf('home', 'the place where you live')

const languageOfChoices = (): ReadonlyArray<string | null | undefined> =>
  screen.getAllByRole('radio').map((choice) => choice.closest('label')?.getAttribute('lang'))

it('marks the word and its frame as English', async () => {
  await openWith()

  expect(screen.getByRole('heading', { name: 'home' }).getAttribute('lang')).toBe('en')
  expect(screen.getByText('We have a home in this town.').getAttribute('lang')).toBe('en')
})

it('keeps the answer off the block', async () => {
  await openWith()

  const block = within(screen.getByRole('region', { name: 'home' }))
  expect(block.queryByRole('radio')).toBeNull()
  expect(block.queryByRole('button')).toBeNull()
})

it('marks each choice as Spanish with Spanish help', async () => {
  await openWith(homeDue, { chromePhase: 'english' })

  expect(languageOfChoices()).toEqual(['es', 'es'])
})

it('marks each choice as English without Spanish help', async () => {
  await openWith(homeInEnglish, withoutSpanish)

  expect(languageOfChoices()).toEqual(['en', 'en'])
})

it('sends the chosen meaning by its id', async () => {
  const api = await openWith()
  const answered = vi.fn((_request: unknown) => graded(wrong))
  api.answerReviewAnswer = answered

  await chooseAndCheck('hogar')

  expect(answered.mock.calls).toEqual([[{ answer: 'choice-home' }]])
  expect(api.asked).toContain('/api/reviews/word-home/answer')
})

it('says the check waits for a choice', async () => {
  const api = await openWith()

  const check = screen.getByRole('button', {
    name: es.reviewCheck(),
    description: es.reviewCheckNoChoice(),
  })
  fireEvent.click(check)
  await settle()

  expect(sentTo(api, '/answer')).toBe(0)
})

it('shows the chosen meaning beside the right one after a wrong answer', async () => {
  const api = await openWith()
  api.answerReviewAnswer = () => graded({ ...wrong, word: 'home', gloss: 'hogar' })

  await chooseAndCheck('dinero')

  const verdict = within(screen.getByRole('region', { name: es.reviewWrong() }))
  expect(verdict.getByText('dinero').getAttribute('lang')).toBe('es')
  expect(verdict.getByText('hogar').getAttribute('lang')).toBe('es')
})

it('marks both meanings of a wrong answer as English without Spanish help', async () => {
  const api = await openWith(homeInEnglish, withoutSpanish)
  api.answerReviewAnswer = () => graded({ ...wrong, gloss: 'the place where you live' })

  fireEvent.click(screen.getByRole('radio', { name: 'dinero' }))
  fireEvent.click(screen.getByRole('button', { name: en.reviewCheck() }))
  await settle()

  const verdict = within(screen.getByRole('region', { name: en.reviewWrong() }))
  expect(verdict.getByText('dinero').getAttribute('lang')).toBe('en')
  expect(verdict.getByText('the place where you live').getAttribute('lang')).toBe('en')
})

it('holds the choices once the verdict shows', async () => {
  const api = await openWith()
  api.answerReviewAnswer = () => graded(wrong)

  await chooseAndCheck('dinero')

  const choices = screen.getByRole('group', { name: es.reviewRecognitionPrompt() })
  expect(choices).toHaveProperty('disabled', true)
})

it('says why a choice was not checked when the api is stopped', async () => {
  const api = await openWith()
  api.isStopped = true

  await chooseAndCheck('hogar')

  expect(screen.getByRole('alert').textContent).toBe(es.refusalUnexpected())
})
