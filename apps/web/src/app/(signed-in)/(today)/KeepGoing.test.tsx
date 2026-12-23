import { en, es } from '@mygame/catalog'
import type { KeepGoingFrames, LearnerNextStep } from '@mygame/contracts'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { expect, it, vi } from 'vitest'
import { caughtUp, learnerAt, studyLesson } from '@/learner/learnerAt.testSupport'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { type FakeApi, reviewsDue, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { openToday } from './openToday.testSupport'

const caughtUpWithText: LearnerNextStep = {
  kind: 'caughtUp',
  reason: 'lessonsDone',
  text: { id: 'text-31', title: 'The New Shop', fromLessonId: 'lesson-31' },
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
          { text: ' is here.', support: null, isReadWord: false },
        ],
      ],
    },
  ],
}

const openTodayAt = async (
  nextStep: LearnerNextStep,
  start: Partial<FakeApi> = {},
): Promise<FakeApi> => {
  const api = startFakeApi({ learner: learnerAt(nextStep), frames: riverFrames, ...start })
  await openToday()
  return api
}

const readMore = (): HTMLElement => screen.getByRole('region', { name: es.todayKeepGoing() })

const queryReadMore = (): HTMLElement | null =>
  screen.queryByRole('region', { name: es.todayKeepGoing() })

const framesDrawn = (): ReadonlyArray<string | null> =>
  within(readMore())
    .getAllByRole('paragraph')
    .filter(({ lang }) => lang === 'en')
    .map(({ textContent }) => textContent)

const tryAgainButton = (): HTMLElement =>
  within(readMore()).getByRole('button', { name: es.lessonsTryAgain() })

const tryAgain = (): Promise<void> => act(async () => void fireEvent.click(tryAgainButton()))

it('opens the newest text, titled in English', async () => {
  await openTodayAt(caughtUpWithText)

  const link = within(readMore()).getByRole('link', { name: 'The New Shop' })

  expect(link.getAttribute('href')).toBe('/learn/texts/text-31')
  expect(within(link).getByText('The New Shop').lang).toBe('en')
})

it.each([
  ['caught up', caughtUp],
  ['a lesson to study', studyLesson(1)],
])('draws the frames at %s when no text is open', async (_step, nextStep) => {
  await openTodayAt(nextStep)

  expect(framesDrawn()).toEqual(['I live by the river río.', 'The boat is here.'])
})

it('marks the word each frame is for', async () => {
  await openTodayAt(caughtUp)

  expect(within(readMore()).getByRole('strong').textContent).toBe('river')
})

it('shows what a word means at a tap', async () => {
  await openTodayAt(caughtUp)

  fireEvent.click(within(readMore()).getByRole('button', { name: 'boat' }))

  expect(within(readMore()).getByText('bote').lang).toBe('es')
})

it('is not drawn with neither a text nor a frame', async () => {
  await openTodayAt(caughtUp, { frames: { words: [] } })

  expect(queryReadMore()).toBeNull()
})

it('is not drawn while reviews are due', async () => {
  await openTodayAt(reviewsDue(3))

  expect(queryReadMore()).toBeNull()
})

it('is titled in English under none', async () => {
  startFakeApi({
    learner: learnerAt(caughtUpWithText, { scaffold: 'none', chromePhase: 'english' }),
  })

  await openToday()

  expect(screen.getByRole('region', { name: en.todayKeepGoing() })).toBeDefined()
})

it('says the frames could not be read and keeps the rest of Today', async () => {
  await openTodayAt(caughtUp, { framesStatus: 500 })

  expect(within(readMore()).getByRole('alert').textContent).toBe(es.refusalUnexpected())
  expect(screen.getByRole('region', { name: es.todayStartHere() })).toBeDefined()
})

it('reads the frames again at a try', async () => {
  const api = await openTodayAt(caughtUp, { framesStatus: 500 })
  api.framesStatus = 200

  await tryAgain()

  expect(framesDrawn()).toHaveLength(2)
})

it('shows its button working while a try is unanswered', async () => {
  await openTodayAt(caughtUp, { framesStatus: 500 })
  vi.stubGlobal('fetch', () => new Promise(() => undefined))

  await tryAgain()

  expect(tryAgainButton().getAttribute('aria-busy')).toBe('true')
})

it('keeps the screen and the focus at a try while the api is stopped', async () => {
  const api = await openTodayAt(caughtUp, { framesStatus: 500 })
  api.isStopped = true
  tryAgainButton().focus()

  await tryAgain()

  expect(fakeRouter.refresh).not.toHaveBeenCalled()
  expect(document.activeElement).toBe(tryAgainButton())
})

it('draws the frames of the last read when the player comes back', async () => {
  const api = await openTodayAt(caughtUp)
  api.frames = { words: [] }

  await act(async () => fakeRouter.refresh())

  expect(queryReadMore()).toBeNull()
})
