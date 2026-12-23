import { es } from '@mygame/catalog'
import type { DueReview, ReviewVerdict } from '@mygame/contracts'
import { screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import {
  type FakeApi,
  knownLearner,
  refusedWith,
  startFakeApi,
} from '@/testing/startFakeApi.testSupport'
import {
  answerField,
  answersOnce,
  button,
  chooseAndCheck,
  comeBackAfterASecond,
  farmDue,
  graded,
  holdNextRead,
  homeDue,
  openReviews,
  press,
  recallDue,
  reviewsOf,
  right,
  roadDue,
  secondsAfterRead,
  sentenceDue,
  settle,
  type,
  typeAndCheck,
  wrong,
} from './openReviews.testSupport'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownLearner.readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const openWith = async (...due: ReadonlyArray<DueReview>): Promise<FakeApi> => {
  const api = startFakeApi({ reviews: reviewsOf(...due) })
  await openReviews()
  return api
}

const wordOnCard = (): string | null | undefined =>
  screen.queryByRole('heading', { level: 2 })?.textContent

const refusesAsNotDue = (api: FakeApi, ...dueNow: ReadonlyArray<DueReview>): void => {
  api.answerReviewAnswer = () => {
    api.reviews = reviewsOf(...dueNow)
    return refusedWith({ kind: 'ReviewNotDue' }, 409)
  }
}

it('draws the first review due', async () => {
  await openWith(homeDue, farmDue)

  expect(wordOnCard()).toBe('home')
})

it('draws the next card at once, while the reviews are read again', async () => {
  const api = await openWith(homeDue, farmDue)
  answersOnce(api, right, farmDue)
  const finishRead = holdNextRead()

  await chooseAndCheck('hogar')
  await press(es.reviewNext())

  expect(wordOnCard()).toBe('farm')
  await finishRead()
  expect(wordOnCard()).toBe('farm')
})

it('draws neither of two cards answered before one read ends', async () => {
  const api = await openWith(homeDue, farmDue, roadDue)
  answersOnce(api, right, roadDue)
  const finishRead = holdNextRead()

  await chooseAndCheck('hogar')
  await press(es.reviewNext())
  await chooseAndCheck('granja')
  await press(es.reviewNext())

  expect(wordOnCard()).toBe('road')
  await finishRead()
})

it('can check the next card while the reviews are read again', async () => {
  const api = await openWith(homeDue, farmDue)
  answersOnce(api, right, farmDue)
  const finishRead = holdNextRead()

  await chooseAndCheck('hogar')
  await press(es.reviewNext())
  await chooseAndCheck('granja')

  expect(screen.getByRole('region', { name: es.reviewCorrect() })).toBeDefined()
  await finishRead()
})

it('says that next waits for the reviews after the last card', async () => {
  const api = await openWith(homeDue)
  answersOnce(api, right)
  const finishRead = holdNextRead()

  await chooseAndCheck('hogar')

  const waiting = screen.getByRole('button', {
    name: es.reviewNext(),
    description: es.reviewLoading(),
  })
  expect(waiting.getAttribute('aria-busy')).toBe('true')
  await finishRead()
})

it('keeps the last card when next is pressed before the reviews are read', async () => {
  const api = await openWith(homeDue)
  answersOnce(api, right)
  const finishRead = holdNextRead()

  await chooseAndCheck('hogar')
  await press(es.reviewNext())

  expect(wordOnCard()).toBe('home')
  await finishRead()
})

it('draws the end after the last card', async () => {
  const api = await openWith(homeDue)
  answersOnce(api, right)

  await chooseAndCheck('hogar')
  await press(es.reviewNext())

  expect(screen.getByText(es.reviewNoCards())).toBeDefined()
})

it('draws a word again when it comes back due', async () => {
  const api = await openWith(homeDue)
  answersOnce(api, wrong, { ...homeDue, dueAt: secondsAfterRead(0) })

  await chooseAndCheck('dinero')
  await press(es.reviewNext())

  expect(wordOnCard()).toBe('home')
  expect(screen.queryByRole('radio', { checked: true })).toBeNull()
})

it('draws the recall behind a sentence', async () => {
  await openWith(sentenceDue, homeDue)

  expect(wordOnCard()).toBe('home')
})

const compared: ReviewVerdict = {
  kind: 'comparison',
  word: 'school',
  frame: [{ text: "We're", isMissed: true }],
  typed: [{ text: 'school', isExtra: false }],
}

it('leaves a word to the phone when its answer comes back compared', async () => {
  const api = await openWith(recallDue)
  answersOnce(api, compared, sentenceDue)

  await typeAndCheck('school')

  expect(screen.getByText(es.reviewSentencesOnPhone())).toBeDefined()
})

it('gives way to the next card when the review was answered on the phone', async () => {
  const api = await openWith(recallDue, homeDue)
  refusesAsNotDue(api, homeDue)

  await typeAndCheck('school')

  expect(wordOnCard()).toBe('home')
  expect(screen.queryByRole('alert')).toBeNull()
})

it('gives way to the end when the last review was answered on the phone', async () => {
  const api = await openWith(recallDue)
  refusesAsNotDue(api)

  await typeAndCheck('school')

  expect(screen.getByText(es.reviewNoCards())).toBeDefined()
})

it('gives way when the hint of a review answered on the phone is refused', async () => {
  const api = await openWith(recallDue, homeDue)
  api.reviewHintAnswer = () => {
    api.reviews = reviewsOf(homeDue)
    return refusedWith({ kind: 'ReviewNotDue' }, 409)
  }

  await press(es.reviewAskHint())

  expect(wordOnCard()).toBe('home')
})

it('starts a card over when the api refuses a choice it still asks for', async () => {
  const api = await openWith(homeDue)
  api.answerReviewAnswer = () => refusedWith({ kind: 'UnknownChoice' }, 409)

  await chooseAndCheck('hogar')

  expect(wordOnCard()).toBe('home')
  expect(screen.queryByRole('radio', { checked: true })).toBeNull()
})

it('shows an answered card as being checked until it gives way', async () => {
  const api = await openWith(recallDue, homeDue)
  refusesAsNotDue(api, homeDue)
  const finishRead = holdNextRead()

  await typeAndCheck('school')

  expect(wordOnCard()).toBe('escuela')
  expect(button(es.reviewCheck()).getAttribute('aria-busy')).toBe('true')
  await finishRead()
  expect(wordOnCard()).toBe('home')
})

it('shows no failure on an answered card until it gives way', async () => {
  const api = await openWith(recallDue, homeDue)
  refusesAsNotDue(api, homeDue)
  const finishRead = holdNextRead()

  await typeAndCheck('school')

  expect(screen.queryByRole('alert')).toBeNull()
  await finishRead()
})

it('shows no failure when a refused hint makes the card give way', async () => {
  const api = await openWith(recallDue, homeDue)
  api.reviewHintAnswer = () => refusedWith({ kind: 'ReviewNotDue' }, 409)
  const finishRead = holdNextRead()

  await press(es.reviewAskHint())

  expect(screen.queryByRole('alert')).toBeNull()
  await finishRead()
})

it('moves the focus to the title with the next card', async () => {
  const api = await openWith(homeDue, farmDue)
  answersOnce(api, right, farmDue)

  await chooseAndCheck('hogar')
  await press(es.reviewNext())

  expect(document.activeElement).toBe(screen.getByRole('heading', { level: 1 }))
})

it.each<[string, (api: FakeApi) => void]>([
  ['the reviews are read', () => undefined],
  [
    'only the reviews fail',
    (api) => {
      api.reviewsStatus = 500
    },
  ],
  [
    'another review comes first',
    (api) => {
      api.reviews = reviewsOf(farmDue, recallDue)
    },
  ],
])('keeps what was typed, the hint and the focus on coming back when %s', async (_case, change) => {
  const api = await openWith(recallDue)
  await press(es.reviewAskHint())
  type('scho')
  answerField().focus()
  change(api)

  await comeBackAfterASecond()

  expect(answerField()).toHaveProperty('value', 'scho')
  expect(document.activeElement).toBe(answerField())
  expect(screen.getByText(es.reviewHint({ firstLetter: 's', letterCount: 8 }))).toBeDefined()
})

it('keeps the focus of a card not touched yet when only the reviews fail', async () => {
  const api = await openWith(recallDue)
  answerField().focus()
  api.reviewsStatus = 500

  await comeBackAfterASecond()

  expect(document.activeElement).toBe(answerField())
})

it('keeps the choice when only the reviews fail on coming back', async () => {
  const api = await openWith(homeDue)
  screen.getByRole('radio', { name: 'hogar' }).click()
  await settle()
  api.reviewsStatus = 500

  await comeBackAfterASecond()

  expect(screen.getByRole('radio', { checked: true })).toHaveProperty('value', 'choice-home')
})

it('keeps the verdict and its focus when only the reviews fail on coming back', async () => {
  const api = await openWith(homeDue)
  api.answerReviewAnswer = () => graded(wrong)
  await chooseAndCheck('dinero')
  api.reviewsStatus = 500

  await comeBackAfterASecond()

  expect(document.activeElement).toBe(screen.getByRole('region', { name: es.reviewWrong() }))
})

it('says the reviews could not be read once the card is left', async () => {
  const api = await openWith(homeDue)
  api.answerReviewAnswer = () => {
    api.reviewsStatus = 500
    return graded(right)
  }

  await chooseAndCheck('hogar')
  await press(es.reviewNext())

  expect(screen.getByRole('alert').textContent).toBe(es.reviewFailed())
})
