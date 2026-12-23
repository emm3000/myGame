import { en, es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { act, fireEvent, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { shownLinesDrawnAlone } from '@/copy/lineDrawnAlone.testSupport'
import { type FakeApi, knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import {
  answerField,
  button,
  graded,
  holdNextRead,
  openReviews,
  press,
  recallDue,
  reviewsOf,
  right,
  sentTo,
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

const openWith = async (learner: Partial<LearnerOverview> = {}): Promise<FakeApi> => {
  const api = startFakeApi({
    learner: { ...knownLearner, ...learner },
    reviews: reviewsOf(recallDue),
  })
  await openReviews()
  return api
}

const unanswered = (): Promise<Response> => new Promise(() => undefined)

const hintLine = es.reviewHint({ firstLetter: 's', letterCount: 8 })

const pressTwiceAtOnce = (name: string): Promise<void> =>
  act(async () => {
    fireEvent.click(button(name))
    fireEvent.click(button(name))
  })

it('asks for the meaning in a labelled English field', async () => {
  await openWith()

  expect(screen.getByText('escuela').getAttribute('lang')).toBe('es')
  expect(screen.getByText("We're at ____.").getAttribute('lang')).toBe('en')
  expect(answerField().getAttribute('lang')).toBe('en')
})

it('marks the meaning as English without Spanish help', async () => {
  await openWith({ scaffold: 'none', chromePhase: 'english' })

  expect(screen.getByRole('heading', { name: 'escuela' }).getAttribute('lang')).toBe('en')
})

it('keeps the card in Spanish under an English title in the English phase', async () => {
  await openWith({ chromePhase: 'english' })

  expect(shownLinesDrawnAlone(en.reviewTitle(), 'en')).toHaveLength(1)
  for (const line of [es.reviewRecallPrompt(), es.reviewAnswerField(), es.reviewCheck()]) {
    expect(shownLinesDrawnAlone(line, 'es')).toHaveLength(1)
  }
})

it('is written in English without Spanish help', async () => {
  await openWith({ scaffold: 'none', chromePhase: 'english' })

  for (const line of [en.reviewRecallPrompt(), en.reviewAnswerField(), en.reviewCheck()]) {
    expect(shownLinesDrawnAlone(line, 'en')).toHaveLength(1)
  }
})

it('takes no more than the 100 characters the api accepts', async () => {
  await openWith()

  expect(answerField().getAttribute('maxLength')).toBe('100')
})

it('sends the answer exactly as typed', async () => {
  const api = await openWith()
  const answered = vi.fn((_request: unknown) => graded(right))
  api.answerReviewAnswer = answered

  await typeAndCheck(' Scool ')

  expect(answered.mock.calls).toEqual([[{ answer: ' Scool ' }]])
})

it('says the check waits for an answer', async () => {
  await openWith()

  const check = screen.getByRole('button', {
    name: es.reviewCheck(),
    description: es.reviewCheckEmpty(),
  })
  expect(check.getAttribute('aria-disabled')).toBe('true')
})

it('sends nothing when enter is pressed in the empty field', async () => {
  const api = await openWith()

  fireEvent.submit(answerField())
  await settle()

  expect(sentTo(api, '/answer')).toBe(0)
})

it('says the answer is being checked', async () => {
  const api = await openWith()
  api.answerReviewAnswer = unanswered

  await typeAndCheck('school')

  const check = screen.getByRole('button', {
    name: es.reviewCheck(),
    description: es.reviewChecking(),
  })
  expect(check.getAttribute('aria-busy')).toBe('true')
})

it('sends one answer on a double click', async () => {
  const api = await openWith()
  api.answerReviewAnswer = unanswered
  type('school')

  await pressTwiceAtOnce(es.reviewCheck())

  expect(sentTo(api, '/answer')).toBe(1)
})

it('shows the verdict before the reviews are read again', async () => {
  const api = await openWith()
  api.answerReviewAnswer = () => graded(right)
  const finishRead = holdNextRead()

  await typeAndCheck('school')

  expect(screen.getByRole('region', { name: es.reviewCorrect() })).toBeDefined()
  await finishRead()
})

it('shows what was sent, not what was typed while it was checked', async () => {
  const api = await openWith()
  let answer = (_response: Response): void => undefined
  api.answerReviewAnswer = () =>
    new Promise((resolve) => {
      answer = resolve
    })
  await typeAndCheck('house')
  type('houses')

  answer(graded(wrong))
  await settle()

  expect(screen.getByText('house')).toBeDefined()
})

it('asks to check again after a near-miss', async () => {
  const api = await openWith()
  api.answerReviewAnswer = () => graded({ kind: 'nearMiss' })

  await typeAndCheck('scool')

  expect(screen.getByRole('status').textContent).toBe(es.reviewNearMiss())
})

it('keeps what was typed after a near-miss', async () => {
  const api = await openWith()
  api.answerReviewAnswer = () => graded({ kind: 'nearMiss' })

  await typeAndCheck('scool')

  expect(answerField()).toHaveProperty('value', 'scool')
})

it('can check again after a near-miss', async () => {
  const api = await openWith()
  api.answerReviewAnswer = () => graded({ kind: 'nearMiss' })
  await typeAndCheck('scool')
  api.answerReviewAnswer = () => graded(right)

  await typeAndCheck('school')

  expect(screen.getByRole('region', { name: es.reviewCorrect() })).toBeDefined()
})

it('holds what was typed once the verdict shows', async () => {
  const api = await openWith()
  api.answerReviewAnswer = () => graded(right)

  await typeAndCheck('school')

  expect(answerField()).toHaveProperty('disabled', true)
})

it('shows one line for each word of the hint', async () => {
  const api = await openWith()
  api.reviewHintAnswer = () =>
    Response.json({
      words: [
        { firstLetter: 'g', letterCount: 4 },
        { firstLetter: 'u', letterCount: 2 },
      ],
    })

  await press(es.reviewAskHint())

  expect(screen.getByText(es.reviewHint({ firstLetter: 'g', letterCount: 4 }))).toBeDefined()
  expect(screen.getByText(es.reviewHint({ firstLetter: 'u', letterCount: 2 }))).toBeDefined()
  expect(api.asked).toContain('/api/reviews/word-school/hint')
})

it('reads nothing again for a hint', async () => {
  const api = await openWith()

  await press(es.reviewAskHint())

  expect(api.asked.at(-1)).toBe('/api/reviews/word-school/hint')
})

it('holds the hint while an answer is checked', async () => {
  const api = await openWith()
  api.answerReviewAnswer = unanswered

  await typeAndCheck('school')
  await press(es.reviewAskHint())

  expect([sentTo(api, '/answer'), sentTo(api, '/hint')]).toEqual([1, 0])
  expect(
    screen.getByRole('button', {
      name: es.reviewAskHint(),
      description: es.placementWaitForOther(),
    }),
  ).toBeDefined()
})

it('holds the check while a hint is on its way', async () => {
  const api = await openWith()
  api.reviewHintAnswer = unanswered
  type('school')

  await press(es.reviewAskHint())
  await press(es.reviewCheck())

  expect([sentTo(api, '/answer'), sentTo(api, '/hint')]).toEqual([0, 1])
  expect(
    screen.getByRole('button', {
      name: es.reviewCheck(),
      description: es.placementWaitForOther(),
    }),
  ).toBeDefined()
})

it('keeps the answer, the hint and the reason when the api is stopped', async () => {
  const api = await openWith()
  await press(es.reviewAskHint())
  api.isStopped = true

  await typeAndCheck('school')

  expect(screen.getByRole('alert').textContent).toBe(es.refusalUnexpected())
  expect(answerField()).toHaveProperty('value', 'school')
  expect(screen.getByText(hintLine)).toBeDefined()
})

it('sends the answer again at a second try', async () => {
  const api = await openWith()
  api.answerReviewAnswer = () => graded(right)
  api.isStopped = true
  await typeAndCheck('school')
  api.isStopped = false

  await press(es.reviewCheck())

  expect(screen.getByRole('region', { name: es.reviewCorrect() })).toBeDefined()
  expect(screen.queryByRole('alert')).toBeNull()
})

it('says why a hint did not come', async () => {
  const api = await openWith()
  api.isStopped = true

  await press(es.reviewAskHint())

  expect(screen.getByRole('alert').textContent).toBe(es.refusalUnexpected())
})

it('can ask again for a hint that did not come', async () => {
  const api = await openWith()
  api.isStopped = true
  await press(es.reviewAskHint())
  api.isStopped = false

  await press(es.reviewAskHint())

  expect(screen.getByText(hintLine)).toBeDefined()
})

it('takes the failure of a hint away once the answer is checked', async () => {
  const api = await openWith()
  api.answerReviewAnswer = () => graded(right)
  api.isStopped = true
  await press(es.reviewAskHint())
  api.isStopped = false

  await typeAndCheck('school')

  expect(screen.queryByRole('alert')).toBeNull()
})

it('takes the failure of an answer away once the hint comes', async () => {
  const api = await openWith()
  api.isStopped = true
  await typeAndCheck('school')
  api.isStopped = false

  await press(es.reviewAskHint())

  expect(screen.queryByRole('alert')).toBeNull()
})
