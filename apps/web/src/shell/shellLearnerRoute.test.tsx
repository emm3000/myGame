import { en, es } from '@mygame/catalog'
import type { LearnerOverview, Reviews } from '@mygame/contracts'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownLearner, knownPlayer, stubApiClient } from '../auth/stubApiClient.testSupport'

const readAt = Date.parse(knownLearner.readAt)

beforeEach(() => {
  vi.useFakeTimers({ now: readAt })
})

afterEach(() => {
  vi.useRealTimers()
})

const passSeconds = async (seconds: number): Promise<void> => {
  await act(() => vi.advanceTimersByTimeAsync(seconds * 1000))
}

const instantAfter = (seconds: number): string => new Date(readAt + seconds * 1000).toISOString()

const signedInClient = (overrides: Partial<ApiClient>): ApiClient =>
  stubApiClient({ currentPlayer: async () => knownPlayer, ...overrides })

const learnerHolding = (
  reviewsDue: number,
  retained: number,
  overrides: Partial<LearnerOverview> = {},
): LearnerOverview => ({
  ...knownLearner,
  nextStep:
    reviewsDue === 0
      ? knownLearner.nextStep
      : {
          kind: 'reviews',
          count: reviewsDue,
          formats: { recognition: reviewsDue, recall: 0, sentence: 0 },
          readFirst: [],
          lessonId: null,
        },
  learning: { retainedWords: { count: retained, total: 5 } },
  ...overrides,
})

const ringNames = (): ReadonlyArray<string | null> =>
  screen.queryAllByRole('img').map((image) => image.getAttribute('aria-label'))

const tabNames = (): ReadonlyArray<string | null> =>
  within(screen.getByRole('navigation', { name: es.shellTitle() }))
    .getAllByRole('link')
    .map((tab) => tab.textContent)

it('the ring, the reviews count and the chrome follow the learner read', async () => {
  const learner = learnerHolding(4, 3, { scaffold: 'none', chromePhase: 'english' })
  renderAppAt('/me', signedInClient({ learner: async () => ({ ok: true, value: learner }) }))
  await passSeconds(0)

  expect(ringNames()).toEqual([en.shellRetainedWords({ count: 3, total: 5 })])
  expect(tabNames()).toEqual([
    en.shellNavigationToday(),
    expect.stringContaining(en.reviewDue({ count: '4' })),
    expect.any(String),
  ])
})

const dueReview: Reviews['due'][number] = {
  wordId: 'word-2',
  lessonId: 'lesson-2',
  dueAt: instantAfter(-60),
  mode: 'recall',
  gloss: 'río',
  gappedFrame: [{ text: 'The ____ is cold.', support: null }],
}

it('a review answered moves the ring and the count with one learner read', async () => {
  let answers = 0
  const learner = vi.fn<ApiClient['learner']>(async () => ({
    ok: true,
    value: learnerHolding(2 - answers, 2 + answers),
  }))
  const client = signedInClient({
    learner,
    reviews: async () => ({
      ok: true,
      value: { due: [dueReview], readFirst: [], nextDueAt: null, readAt: knownLearner.readAt },
    }),
    answerReview: async () => {
      answers += 1
      return { ok: true, value: { verdict: { kind: 'nearMiss' } } }
    },
  })
  const router = renderAppAt('/reviews', client)
  await passSeconds(0)
  const readsBefore = learner.mock.calls.length

  fireEvent.change(screen.getByRole('textbox'), { target: { value: 'river' } })
  fireEvent.click(screen.getByRole('button', { name: es.reviewCheck() }))
  await passSeconds(0)
  const ringAfterAnswer = ringNames()
  await act(() => router.navigate({ href: '/me' }))
  await passSeconds(0)

  expect([readsBefore, learner.mock.calls.length]).toEqual([1, 2])
  expect(ringAfterAnswer).toEqual([es.shellRetainedWords({ count: 3, total: 5 })])
  expect(tabNames()).toContainEqual(expect.stringContaining(es.reviewDue({ count: '1' })))
})

it('reads the learner once for the layout and every screen that draws it', async () => {
  const learner = vi.fn<ApiClient['learner']>(async () => ({ ok: true, value: knownLearner }))
  const router = renderAppAt('/', signedInClient({ learner }))
  await passSeconds(0)

  for (const href of ['/learn', '/learn/lessons/lesson-1', '/reviews', '/']) {
    await act(() => router.navigate({ href }))
    await passSeconds(0)
  }

  expect(learner).toHaveBeenCalledTimes(1)
})

it('raises the count when a review falls due while the screen is open', async () => {
  const learner: ApiClient['learner'] = async () => ({
    ok: true,
    value:
      Date.now() < readAt + 30_000
        ? learnerHolding(0, 2, { nextDueAt: instantAfter(30) })
        : learnerHolding(1, 2, { readAt: instantAfter(30) }),
  })
  renderAppAt('/me', signedInClient({ learner }))
  await passSeconds(0)
  const tabsBefore = tabNames()

  await passSeconds(30)

  const due = es.reviewDue({ count: '1' })
  expect(tabsBefore.join()).not.toContain(due)
  expect(tabNames().join()).toContain(due)
})

const failedRead: Awaited<ReturnType<ApiClient['learner']>> = {
  ok: false,
  refusal: 'Unexpected',
  error: undefined,
}

it('clears the last review from Today and the bar within a minute of its failed learner read', async () => {
  let due = [dueReview]
  const learner = vi
    .fn<ApiClient['learner']>()
    .mockResolvedValueOnce({ ok: true, value: learnerHolding(1, 2) })
    .mockResolvedValueOnce(failedRead)
    .mockResolvedValue({ ok: true, value: learnerHolding(0, 2) })
  const client = signedInClient({
    learner,
    reviews: async () => ({
      ok: true,
      value: { due, readFirst: [], nextDueAt: null, readAt: knownLearner.readAt },
    }),
    answerReview: async () => {
      due = []
      return { ok: true, value: { verdict: { kind: 'nearMiss' } } }
    },
  })
  const router = renderAppAt('/reviews', client)
  await passSeconds(0)
  fireEvent.change(screen.getByRole('textbox'), { target: { value: 'river' } })
  fireEvent.click(screen.getByRole('button', { name: es.reviewCheck() }))
  await passSeconds(0)
  await act(() => router.navigate({ href: '/' }))
  await passSeconds(0)
  const todayBefore = document.body.textContent

  await passSeconds(60)

  const oneDue = es.reviewDue({ count: '1' })
  expect(todayBefore).toContain(oneDue)
  expect(document.body.textContent).not.toContain(oneDue)
})

it('raises the count within a minute when the read at the next due review fails', async () => {
  const learner = vi
    .fn<ApiClient['learner']>()
    .mockResolvedValueOnce({
      ok: true,
      value: learnerHolding(0, 2, { nextDueAt: instantAfter(30) }),
    })
    .mockResolvedValueOnce(failedRead)
    .mockResolvedValueOnce(failedRead)
    .mockResolvedValue({ ok: true, value: learnerHolding(1, 2, { readAt: instantAfter(150) }) })
  renderAppAt('/me', signedInClient({ learner }))
  await passSeconds(0)
  await passSeconds(30)
  await passSeconds(60)
  const tabsAfterTwoFailures = tabNames().join()

  await passSeconds(60)

  const oneDue = es.reviewDue({ count: '1' })
  expect(tabsAfterTwoFailures).not.toContain(oneDue)
  expect(tabNames().join()).toContain(oneDue)
})

it.each<[string, ApiClient['learner']]>([
  ['fails', async () => ({ ok: false, refusal: 'Unexpected', error: undefined })],
  ['is pending', () => new Promise(() => undefined)],
])(
  'keeps the shell in the language the player signed in with while the learner read %s',
  async (_state, learner) => {
    renderAppAt(
      '/me',
      signedInClient({
        currentPlayer: async () => ({ ...knownPlayer, scaffold: 'none', chromePhase: 'english' }),
        learner,
      }),
    )
    await passSeconds(0)

    expect(ringNames()).toEqual([])
    expect(tabNames()).toEqual([
      en.shellNavigationToday(),
      en.shellNavigationLearn(),
      en.shellNavigationMe(),
    ])
  },
)

const focusWindow = async (): Promise<void> => {
  await act(async () => void window.dispatchEvent(new Event('focus')))
  await passSeconds(0)
}

it('reads the learner again when the player comes back to the window', async () => {
  const learner = vi
    .fn<ApiClient['learner']>()
    .mockResolvedValueOnce({ ok: true, value: learnerHolding(3, 2) })
    .mockResolvedValue({ ok: true, value: learnerHolding(1, 2) })
  renderAppAt('/me', signedInClient({ learner }))
  await passSeconds(0)
  await passSeconds(2)

  await focusWindow()

  expect(learner).toHaveBeenCalledTimes(2)
  expect(tabNames().join()).toContain(es.reviewDue({ count: '1' }))
})

type LearnerAnswer = Awaited<ReturnType<ApiClient['learner']>>

it('drops a learner answer sent before the one it already drew', async () => {
  let answerLate = (_: LearnerAnswer): void => undefined
  const lateAnswer = new Promise<LearnerAnswer>((resolve) => {
    answerLate = resolve
  })
  const learner = vi
    .fn<ApiClient['learner']>()
    .mockResolvedValueOnce({ ok: true, value: learnerHolding(3, 2) })
    .mockReturnValueOnce(lateAnswer)
    .mockResolvedValue({ ok: true, value: learnerHolding(1, 2) })
  renderAppAt('/me', signedInClient({ learner }))
  await passSeconds(0)
  await passSeconds(2)
  await focusWindow()
  await focusWindow()

  await act(async () => answerLate({ ok: true, value: learnerHolding(3, 2) }))

  expect(tabNames().join()).toContain(es.reviewDue({ count: '1' }))
})

it('a learner read refused as signed out is sent again on focus and not by the minute', async () => {
  const learner = vi
    .fn<ApiClient['learner']>()
    .mockResolvedValueOnce({ ok: true, value: learnerHolding(3, 2) })
    .mockResolvedValue({ ok: false, refusal: 'SignedOut' })
  renderAppAt('/me', signedInClient({ learner }))
  await passSeconds(0)
  await passSeconds(2)
  await focusWindow()

  await passSeconds(60)
  const readsAfterAMinute = learner.mock.calls.length
  await focusWindow()

  expect([readsAfterAMinute, learner.mock.calls.length]).toEqual([2, 3])
})

it('an older learner answer that arrives late keeps the retry of the newer read that failed', async () => {
  let answerLate = (_: LearnerAnswer): void => undefined
  const lateAnswer = new Promise<LearnerAnswer>((resolve) => {
    answerLate = resolve
  })
  const learner = vi
    .fn<ApiClient['learner']>()
    .mockResolvedValueOnce({ ok: true, value: learnerHolding(3, 2) })
    .mockReturnValueOnce(lateAnswer)
    .mockResolvedValueOnce(failedRead)
    .mockResolvedValue({ ok: true, value: learnerHolding(1, 2) })
  renderAppAt('/me', signedInClient({ learner }))
  await passSeconds(0)
  await passSeconds(2)
  await focusWindow()
  await focusWindow()
  await act(async () => answerLate({ ok: true, value: learnerHolding(2, 2) }))
  const tabsAfterLateAnswer = tabNames().join()

  await passSeconds(60)

  expect(tabsAfterLateAnswer).toContain(es.reviewDue({ count: '2' }))
  expect(tabNames().join()).toContain(es.reviewDue({ count: '1' }))
})

it('a signed-out learner answer that arrives late keeps the retry of the newer read that failed', async () => {
  let answerLate = (_: LearnerAnswer): void => undefined
  const lateAnswer = new Promise<LearnerAnswer>((resolve) => {
    answerLate = resolve
  })
  const learner = vi
    .fn<ApiClient['learner']>()
    .mockResolvedValueOnce({ ok: true, value: learnerHolding(3, 2) })
    .mockReturnValueOnce(lateAnswer)
    .mockResolvedValueOnce(failedRead)
    .mockResolvedValue({ ok: true, value: learnerHolding(1, 2) })
  renderAppAt('/me', signedInClient({ learner }))
  await passSeconds(0)
  await passSeconds(2)
  await focusWindow()
  await focusWindow()
  await act(async () => answerLate({ ok: false, refusal: 'SignedOut' }))
  const readsBefore = learner.mock.calls.length

  await passSeconds(60)

  expect([readsBefore, learner.mock.calls.length]).toEqual([3, 4])
})

it('keeps the newer language of the session over an older learner answer', async () => {
  let scaffoldVersion = 0
  const router = renderAppAt(
    '/me',
    signedInClient({
      currentPlayer: async () =>
        scaffoldVersion === 0
          ? knownPlayer
          : { ...knownPlayer, scaffold: 'none', chromePhase: 'english', scaffoldVersion },
      learner: async () => ({ ok: true, value: knownLearner }),
    }),
  )
  await passSeconds(0)
  scaffoldVersion = 1

  await act(() => router.navigate({ href: '/learn' }))
  await passSeconds(0)

  const englishBar = within(screen.getByRole('navigation', { name: es.shellTitle() }))
  expect(englishBar.getByRole('link', { name: en.shellNavigationLearn() })).toBeDefined()
})

it('draws the chrome in the scaffold the player just picked', async () => {
  let language: Pick<LearnerOverview, 'scaffold' | 'chromePhase' | 'scaffoldVersion'> = knownLearner
  renderAppAt(
    '/me',
    signedInClient({
      changeScaffold: async () => {
        language = { scaffold: 'none', chromePhase: 'english', scaffoldVersion: 1 }
        return { ok: true, value: { ...knownPlayer, ...language } }
      },
      learner: async () => ({ ok: true, value: { ...knownLearner, ...language } }),
    }),
  )
  await passSeconds(0)

  fireEvent.click(screen.getByRole('radio', { name: es.scaffoldNone() }))
  await passSeconds(0)

  expect(tabNames()).toContain(en.shellNavigationToday())
})

it('reads the learner again once the placement is skipped', async () => {
  const learner = vi.fn<ApiClient['learner']>(async () => ({ ok: true, value: knownLearner }))
  renderAppAt(
    '/placement',
    signedInClient({
      learner,
      placement: async () => ({ ok: true, value: { kind: 'offered' } }),
      skipPlacement: async () => ({ ok: true, value: { kind: 'closed', scores: [] } }),
    }),
  )
  await passSeconds(0)
  const readsBefore = learner.mock.calls.length

  fireEvent.click(screen.getByRole('button', { name: es.placementSkip() }))
  await passSeconds(0)

  expect([readsBefore, learner.mock.calls.length]).toEqual([1, 2])
})

it("reads the learner again once the placement's answers are sent", async () => {
  const learner = vi.fn<ApiClient['learner']>(async () => ({ ok: true, value: knownLearner }))
  renderAppAt(
    '/placement',
    signedInClient({
      learner,
      placement: async () => ({
        ok: true,
        value: {
          kind: 'asking',
          band: 1,
          scores: [],
          items: [
            {
              wordId: 'word-house',
              word: 'house',
              choices: [
                { choiceId: 'choice-dog', gloss: 'perro' },
                { choiceId: 'choice-house', gloss: 'casa' },
              ],
            },
          ],
        },
      }),
    }),
  )
  await passSeconds(0)
  const readsBefore = learner.mock.calls.length

  fireEvent.click(screen.getByRole('radio', { name: 'casa' }))
  fireEvent.click(screen.getByRole('button', { name: es.placementSendBand({ band: 1 }) }))
  await passSeconds(0)

  expect([readsBefore, learner.mock.calls.length]).toEqual([1, 2])
})

const signingOutOf = (learner: ApiClient['learner']): ApiClient => {
  let isSignedIn = true
  return stubApiClient({
    currentPlayer: async () => (isSignedIn ? knownPlayer : undefined),
    signOut: async () => {
      isSignedIn = false
      return { ok: true, value: undefined }
    },
    learner,
  })
}

const signOut = async (): Promise<void> => {
  fireEvent.click(screen.getByRole('button', { name: es.shellSignOut() }))
  await passSeconds(2)
}

it('leaves no timer behind once the player signs out', async () => {
  const learner = vi.fn<ApiClient['learner']>(async () => ({
    ok: true,
    value: { ...knownLearner, nextDueAt: instantAfter(300) },
  }))
  renderAppAt('/me', signingOutOf(learner))
  await passSeconds(0)
  const timersBefore = vi.getTimerCount()

  await signOut()

  expect(timersBefore).toBeGreaterThan(0)
  expect(vi.getTimerCount()).toBe(0)
})

it('reads the learner on no focus once the player signs out', async () => {
  const learner = vi.fn<ApiClient['learner']>(async () => ({ ok: true, value: knownLearner }))
  renderAppAt('/me', signingOutOf(learner))
  await passSeconds(2)
  await signOut()
  learner.mockClear()

  await focusWindow()

  expect(learner).not.toHaveBeenCalled()
})
