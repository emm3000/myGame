import { es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { act, fireEvent, screen, waitFor, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, type Mock, vi } from 'vitest'
import type { ApiClient, ApiOutcome } from '../api/apiClient'
import { wordReadingOf } from '../lessons/wordReadingOf.testSupport'
import type { BrowserVoice } from '../voice/BrowserVoice'
import { fakeBrowserVoice } from '../voice/fakeBrowserVoice.testSupport'
import { fakeRecorderPorts, takeSaying } from '../voice/fakeRecorderPorts.testSupport'
import { renderAppAt } from './renderAppAt.testSupport'
import { knownLearner, knownPlayer, stubApiClient } from './stubApiClient.testSupport'

beforeEach(() => {
  vi.spyOn(navigator, 'language', 'get').mockReturnValue('es-ES')
})

afterEach(() => {
  vi.useRealTimers()
})

it('sends a signed-out visitor to the sign-in screen', async () => {
  renderAppAt('/', stubApiClient({ currentPlayer: async () => undefined }))

  expect(await screen.findByRole('heading', { level: 1, name: es.authSignInTitle() })).toBeDefined()
})

it('returns a player who signs out to the sign-in screen', async () => {
  let isSignedIn = true
  renderAppAt(
    '/me',
    stubApiClient({
      currentPlayer: async () => (isSignedIn ? knownPlayer : undefined),
      signOut: async () => {
        isSignedIn = false
        return { ok: true, value: undefined }
      },
    }),
  )

  fireEvent.click(await screen.findByRole('button', { name: es.shellSignOut() }))

  expect(await screen.findByRole('heading', { level: 1, name: es.authSignInTitle() })).toBeDefined()
})

it('deletes every take at the tap on sign-out, before the api answers', async () => {
  const recorderPorts = fakeRecorderPorts({
    keptTakes: [
      ['This is my home.', takeSaying('home')],
      ['I like this town.', takeSaying('town')],
    ],
  })
  const unansweredSignOut = new Promise<never>(() => undefined)
  renderAppAt(
    '/me',
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      signOut: () => unansweredSignOut,
    }),
    { recorderPorts },
  )

  fireEvent.click(await screen.findByRole('button', { name: es.shellSignOut() }))

  await waitFor(() => expect(recorderPorts.keptTakes.size).toBe(0))
})

it('keeps the takes at a load that finds a session', async () => {
  const recorderPorts = fakeRecorderPorts({
    keptTakes: [['This is my home.', takeSaying('home')]],
  })
  renderAppAt('/me', stubApiClient({ currentPlayer: async () => knownPlayer }), { recorderPorts })

  await screen.findByRole('button', { name: es.shellSignOut() })

  expect(recorderPorts.keptTakes.size).toBe(1)
})

it('draws the failed read at a signed-in address whose session read fails', async () => {
  renderAppAt('/learn', stubApiClient({ currentPlayer: async () => 'unreachable' }))

  expect(await screen.findByRole('heading', { level: 1, name: es.shellTitle() })).toBeDefined()
  expect(screen.getByRole('alert').textContent).toBe(es.refusalUnexpected())
  expect(screen.getByRole('button', { name: es.lessonsTryAgain() })).toBeDefined()
})

const homeLesson: LearnerOverview['lessons'][number] = {
  id: 'lesson-1',
  theme: 'Home',
  topic: 'dayToDay',
  isStudied: true,
  isRetained: false,
  words: [
    {
      wordId: 'lesson-1-1',
      word: 'home',
      standing: 'recognize',
      reading: wordReadingOf('home', 'This is my home.'),
      support: { shown: 'beside', text: 'hogar', language: 'es' },
    },
  ],
  enteringWordCount: 1,
}

const learnerWithHomeLesson = async (): Promise<ApiOutcome<LearnerOverview>> => ({
  ok: true,
  value: { ...knownLearner, lessons: [homeLesson] },
})

it('leaves an error a signed-in screen throws to the app, never to the failed read', async () => {
  const brokenVoice: BrowserVoice = {
    ...fakeBrowserVoice({ canSpeak: true }),
    canSpeak: () => {
      throw new Error('The voice broke')
    },
  }
  renderAppAt(
    '/learn/lessons/lesson-1',
    stubApiClient({ currentPlayer: async () => knownPlayer, learner: learnerWithHomeLesson }),
    { browserVoice: brokenVoice },
  )

  expect(await screen.findByText('Something went wrong!')).toBeDefined()
  expect(screen.queryByRole('button', { name: es.lessonsTryAgain() })).toBeNull()
})

type SessionRead = Awaited<ReturnType<ApiClient['currentPlayer']>>

const clientReadingSessions = (
  ...answers: ReadonlyArray<SessionRead | Promise<SessionRead>>
): ApiClient & { readonly currentPlayer: Mock<ApiClient['currentPlayer']> } => {
  const ahead = [...answers]
  const currentPlayer = vi.fn(async () => ahead.shift())
  return { ...stubApiClient(), currentPlayer }
}

const retryButton = (): Promise<HTMLElement> =>
  screen.findByRole('button', { name: es.lessonsTryAgain() })

const tap = (control: HTMLElement): Promise<void> => act(async () => void fireEvent.click(control))

it('draws no sign-in form at a failed session read', async () => {
  renderAppAt('/learn', clientReadingSessions('unreachable'))

  await retryButton()

  expect(screen.queryByLabelText(es.authPassword())).toBeNull()
})

it('draws no navigation bar at a failed session read', async () => {
  renderAppAt('/learn', clientReadingSessions('unreachable'))

  await retryButton()

  expect(screen.queryByRole('navigation')).toBeNull()
})

it('keeps the address whose session read failed', async () => {
  const router = renderAppAt('/learn', clientReadingSessions('unreachable'))

  await retryButton()

  expect(router.state.location.pathname).toBe('/learn')
})

it('keeps the address of the tab tapped when its session read fails', async () => {
  const router = renderAppAt('/', clientReadingSessions(knownPlayer, 'unreachable'))
  const bar = within(await screen.findByRole('navigation', { name: es.shellTitle() }))

  await tap(bar.getByRole('link', { name: es.shellNavigationLearn() }))
  await retryButton()

  expect(router.state.location.pathname).toBe('/learn')
})

it('opens the screen asked for once a retry reads the player', async () => {
  renderAppAt('/learn', clientReadingSessions('unreachable', knownPlayer))

  await tap(await retryButton())

  expect(
    await screen.findByRole('heading', { level: 1, name: es.shellNavigationLearn() }),
  ).toBeDefined()
})

it('leads to the sign-in screen once a retry finds no session', async () => {
  renderAppAt('/learn', clientReadingSessions('unreachable', undefined, undefined))

  await tap(await retryButton())

  expect(await screen.findByRole('heading', { level: 1, name: es.authSignInTitle() })).toBeDefined()
})

const retryIsWorking = (): string | null =>
  screen.getByRole('button', { name: es.lessonsTryAgain() }).getAttribute('aria-busy')

const heldSessionRead = (): {
  readonly read: Promise<SessionRead>
  readonly answer: (session: SessionRead) => void
} => {
  let answer = (_: SessionRead): void => undefined
  const read = new Promise<SessionRead>((resolve) => {
    answer = resolve
  })
  return { read, answer }
}

it('keeps the failed read when a retry fails again', async () => {
  const { read, answer } = heldSessionRead()
  const router = renderAppAt('/learn', clientReadingSessions('unreachable', read))
  await tap(await retryButton())
  await waitFor(() => expect(retryIsWorking()).toBe('true'))

  await act(async () => answer('unreachable'))
  await waitFor(() => expect(retryIsWorking()).toBeNull())

  expect(screen.getByRole('alert').textContent).toBe(es.refusalUnexpected())
  expect(router.state.location.pathname).toBe('/learn')
})

it('keeps the focus on the retry through a retry that fails again', async () => {
  const { read, answer } = heldSessionRead()
  renderAppAt('/learn', clientReadingSessions('unreachable', read))
  const retry = await retryButton()
  retry.focus()
  await tap(retry)
  await waitFor(() => expect(retryIsWorking()).toBe('true'))
  const focusedWhileUnanswered = document.activeElement

  await act(async () => answer('unreachable'))
  await waitFor(() => expect(retryIsWorking()).toBeNull())

  expect(focusedWhileUnanswered === retry).toBe(true)
  expect(document.activeElement === retry).toBe(true)
})

const alertsIn = (node: Node): number =>
  node instanceof Element
    ? node.querySelectorAll('[role="alert"]').length + Number(node.matches('[role="alert"]'))
    : 0

it('inserts no alert at a retry that reads the player', async () => {
  const { read, answer } = heldSessionRead()
  renderAppAt('/learn', clientReadingSessions('unreachable', read))
  const retry = await retryButton()
  let insertedAlerts = 0
  const countAlerts = (records: ReadonlyArray<MutationRecord>): void => {
    for (const node of records.flatMap((record) => [...record.addedNodes])) {
      insertedAlerts += alertsIn(node)
    }
  }
  const observer = new MutationObserver(countAlerts)
  observer.observe(document, { childList: true, subtree: true })

  await tap(retry)
  await waitFor(() => expect(retryIsWorking()).toBe('true'))
  await act(async () => answer(knownPlayer))
  await screen.findByRole('heading', { level: 1, name: es.shellNavigationLearn() })
  countAlerts(observer.takeRecords())
  observer.disconnect()

  expect(insertedAlerts).toBe(0)
})

it('keeps the failed read drawn, its button working, while a retry is unanswered', async () => {
  vi.useFakeTimers({ shouldAdvanceTime: true })
  const unanswered = new Promise<never>(() => undefined)
  renderAppAt('/learn', clientReadingSessions('unreachable', unanswered))

  await tap(await retryButton())
  await act(() => vi.advanceTimersByTimeAsync(5000))

  expect(screen.getByRole('button', { name: es.lessonsTryAgain() }).getAttribute('aria-busy')).toBe(
    'true',
  )
})

it('reads the session again only at a tap on the retry', async () => {
  vi.useFakeTimers({ shouldAdvanceTime: true })
  const client = clientReadingSessions('unreachable')
  renderAppAt('/learn', client)
  await retryButton()

  await act(async () => {
    window.dispatchEvent(new Event('focus'))
    await vi.advanceTimersByTimeAsync(120_000)
  })

  expect(client.currentPlayer).toHaveBeenCalledTimes(1)
})

it('reads nothing of the learner at a failed session read', async () => {
  const learner = vi.fn<ApiClient['learner']>(async () => ({ ok: true, value: knownLearner }))
  renderAppAt('/learn', { ...clientReadingSessions('unreachable'), learner })

  await retryButton()

  expect(learner).not.toHaveBeenCalled()
})
