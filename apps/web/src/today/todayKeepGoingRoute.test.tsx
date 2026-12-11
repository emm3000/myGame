import { es } from '@mygame/catalog'
import type { KeepGoingFrames, LearnerNextStep } from '@mygame/contracts'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import {
  knownLearner,
  knownPlayer,
  knownTown,
  stubApiClient,
} from '../auth/stubApiClient.testSupport'
import { answeringOnDemand, neverAnswering } from '../design-system/loadingSkeleton.testSupport'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownTown.readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const passSeconds = async (seconds: number): Promise<void> => {
  await act(() => vi.advanceTimersByTimeAsync(seconds * 1000))
}

const newestText = { id: 'text-31', title: 'The New Shop' }

const caughtUpWithText: LearnerNextStep = {
  kind: 'caughtUp',
  reason: 'lessonsDone',
  text: newestText,
}

const caughtUpWithoutText: LearnerNextStep = { ...caughtUpWithText, text: null }

const showToday = async (
  nextStep: LearnerNextStep,
  keepGoingFrames: ApiClient['keepGoingFrames'],
  learner: ApiClient['learner'] = async () => ({
    ok: true,
    value: { ...knownLearner, nextStep },
  }),
): Promise<void> => {
  renderAppAt(
    '/',
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      learner,
      keepGoingFrames,
    }),
  )
  await passSeconds(0)
}

const riverFrames: KeepGoingFrames = {
  words: [
    {
      wordId: 'river',
      frames: [
        [
          { text: 'I live by the ', support: null, isReadWord: false },
          {
            text: 'river',
            support: { shown: 'beside', text: 'río', language: 'es' },
            isReadWord: true,
          },
          { text: '.', support: null, isReadWord: false },
        ],
        [
          { text: 'The ', support: null, isReadWord: false },
          {
            text: 'boat',
            support: { shown: 'onTap', text: 'bote', language: 'es' },
            isReadWord: false,
          },
          { text: ' is on the ', support: null, isReadWord: false },
          {
            text: 'river',
            support: { shown: 'beside', text: 'río', language: 'es' },
            isReadWord: true,
          },
          { text: '.', support: null, isReadWord: false },
        ],
      ],
    },
  ],
}

const answeringFrames: ApiClient['keepGoingFrames'] = async () => ({ ok: true, value: riverFrames })

const readMore = (): HTMLElement => screen.getByRole('region', { name: es.todayKeepGoing() })

it('links the newest open text from Read more', async () => {
  await showToday(caughtUpWithText, answeringFrames)

  const link = within(readMore()).getByRole('link', { name: 'The New Shop' })

  expect(link.getAttribute('href')).toBe('/learn/texts/text-31')
})

const framesDrawn = (): ReadonlyArray<string | null> =>
  within(readMore())
    .getAllByRole('paragraph')
    .filter(({ lang }) => lang === 'en')
    .map(({ textContent }) => textContent)

it('draws the frames the api answers when no text is open', async () => {
  await showToday(caughtUpWithoutText, answeringFrames)

  expect(framesDrawn()).toEqual(['I live by the river río.', 'The boat is on the river río.'])
})

const queryReadMore = (): HTMLElement | null =>
  screen.queryByRole('region', { name: es.todayKeepGoing() })

it('draws no Read more with neither a text nor a frame', async () => {
  await showToday(caughtUpWithoutText, async () => ({ ok: true, value: { words: [] } }))

  expect(queryReadMore()).toBeNull()
})

const refusingFrames: ApiClient['keepGoingFrames'] = async () => ({
  ok: false,
  refusal: 'Unexpected',
})

it('says a failed frames read inside Read more', async () => {
  await showToday(caughtUpWithoutText, refusingFrames)

  expect(within(readMore()).getByRole('alert').textContent).toBe(es.refusalUnexpected())
})

it('leaves the rest of Today drawn after a failed frames read', async () => {
  await showToday(caughtUpWithoutText, refusingFrames)

  expect(
    screen.getAllByRole('heading', { level: 2 }).map(({ textContent }) => textContent),
  ).toEqual([es.todayStartHere(), es.todayCanDoNow(), es.todayKeepGoing()])
})

it('reads the frames again from the retry', async () => {
  const keepGoingFrames = vi
    .fn<ApiClient['keepGoingFrames']>(answeringFrames)
    .mockImplementationOnce(refusingFrames)
  await showToday(caughtUpWithoutText, keepGoingFrames)

  fireEvent.click(within(readMore()).getByRole('button', { name: es.townTryAgain() }))
  await passSeconds(0)

  expect(framesDrawn()).toHaveLength(2)
})

it('keeps the frames drawn when a later read fails', async () => {
  const keepGoingFrames = vi
    .fn<ApiClient['keepGoingFrames']>(refusingFrames)
    .mockImplementationOnce(answeringFrames)
  await showToday(caughtUpWithoutText, keepGoingFrames)

  fireEvent.focus(window)
  await passSeconds(0)

  expect(keepGoingFrames).toHaveBeenCalledTimes(2)
  expect(framesDrawn()).toHaveLength(2)
})

it('reads the frames again when the player comes back to the window', async () => {
  const keepGoingFrames = vi
    .fn<ApiClient['keepGoingFrames']>(async () => ({ ok: true, value: { words: [] } }))
    .mockImplementationOnce(answeringFrames)
  await showToday(caughtUpWithoutText, keepGoingFrames)

  fireEvent.focus(window)
  await passSeconds(0)

  expect(queryReadMore()).toBeNull()
})

const reviewsLead: LearnerNextStep = { kind: 'reviews', count: 3, readFirst: [] }

const secondsAfterRead = (seconds: number): string =>
  new Date(Date.parse(knownTown.readAt) + seconds * 1000).toISOString()

const learnerReadEveryTwoSecondsAs = (
  steps: ReadonlyArray<LearnerNextStep>,
): ApiClient['learner'] =>
  steps.reduce(
    (learner, nextStep, index) =>
      learner.mockResolvedValueOnce({
        ok: true,
        value: {
          ...knownLearner,
          nextStep,
          readAt: secondsAfterRead(index * 2),
          nextDueAt: index === steps.length - 1 ? null : secondsAfterRead((index + 1) * 2),
        },
      }),
    vi.fn<ApiClient['learner']>(),
  )

const offeredWithdrawnOffered = (): ApiClient['learner'] =>
  learnerReadEveryTwoSecondsAs([caughtUpWithoutText, reviewsLead, caughtUpWithoutText])

it('draws no earlier frame when Read more is offered again, until a new read answers', async () => {
  const newRead = answeringOnDemand(riverFrames)
  const keepGoingFrames = vi.fn<ApiClient['keepGoingFrames']>(answeringFrames)
  await showToday(caughtUpWithoutText, keepGoingFrames, offeredWithdrawnOffered())
  await passSeconds(2)
  keepGoingFrames.mockClear()
  keepGoingFrames.mockImplementation(newRead.read)

  await passSeconds(2)
  expect(keepGoingFrames).toHaveBeenCalledTimes(1)
  expect(queryReadMore()).toBeNull()
  newRead.answer()
  await passSeconds(0)

  expect(framesDrawn()).toHaveLength(2)
})

it('drops a frames answer sent before Read more was withdrawn', async () => {
  const earlierRead = answeringOnDemand(riverFrames)
  const keepGoingFrames = vi.fn<ApiClient['keepGoingFrames']>(earlierRead.read)
  await showToday(caughtUpWithoutText, keepGoingFrames, offeredWithdrawnOffered())
  keepGoingFrames.mockImplementation(neverAnswering)
  await passSeconds(2)

  earlierRead.answer()
  await passSeconds(2)

  expect(queryReadMore()).toBeNull()
})

it('drops a frames answer older than the newest read', async () => {
  const older = answeringOnDemand<KeepGoingFrames>({ words: [] })
  const keepGoingFrames = vi
    .fn<ApiClient['keepGoingFrames']>(answeringFrames)
    .mockImplementationOnce(older.read)
  await showToday(caughtUpWithoutText, keepGoingFrames)
  fireEvent.focus(window)
  await passSeconds(0)
  expect(framesDrawn()).toHaveLength(2)

  older.answer()
  await passSeconds(0)

  expect(framesDrawn()).toHaveLength(2)
})

it('asks for no frames while a text is open', async () => {
  const keepGoingFrames = vi.fn<ApiClient['keepGoingFrames']>(answeringFrames)

  await showToday(caughtUpWithText, keepGoingFrames)

  expect(keepGoingFrames).not.toHaveBeenCalled()
})

it('asks for no frames from a player with no town, since the frames read needs a town', async () => {
  const keepGoingFrames = vi.fn<ApiClient['keepGoingFrames']>(answeringFrames)
  renderAppAt(
    '/',
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      town: async () => ({ ok: false, refusal: 'TownNotFound' }),
      learner: async () => ({
        ok: true,
        value: { ...knownLearner, nextStep: caughtUpWithoutText },
      }),
      keepGoingFrames,
    }),
  )
  await passSeconds(0)

  expect(keepGoingFrames).not.toHaveBeenCalled()
})

it('marks the read word of each frame', async () => {
  await showToday(caughtUpWithoutText, answeringFrames)

  expect(
    within(readMore())
      .getAllByRole('strong')
      .map(({ textContent }) => textContent),
  ).toEqual(['river', 'river'])
})

it("opens a word's support on tap", async () => {
  await showToday(caughtUpWithoutText, answeringFrames)

  fireEvent.click(within(readMore()).getByRole('button', { name: 'boat' }))
  await passSeconds(0)

  expect(within(readMore()).getByText('bote').getAttribute('lang')).toBe('es')
})

it('draws no Read more while reviews lead', async () => {
  const keepGoingFrames = vi.fn<ApiClient['keepGoingFrames']>(answeringFrames)

  await showToday(reviewsLead, keepGoingFrames)

  expect(queryReadMore()).toBeNull()
  expect(keepGoingFrames).not.toHaveBeenCalled()
})

it('draws the frames at a lesson to study when no text is open', async () => {
  await showToday({ kind: 'lessonToStudy', lessonId: 'lesson-1', text: null }, answeringFrames)

  expect(framesDrawn()).toHaveLength(2)
})
