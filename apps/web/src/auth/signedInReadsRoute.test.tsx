import { es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { act, fireEvent, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { createApiClient } from '../api/apiClient'
import { renderAppAt } from './renderAppAt.testSupport'
import { knownLearner, knownPlayer } from './stubApiClient.testSupport'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownLearner.readAt) })
  vi.spyOn(navigator, 'language', 'get').mockReturnValue('es-ES')
})

afterEach(() => {
  vi.useRealTimers()
  vi.unstubAllGlobals()
  vi.restoreAllMocks()
  localStorage.clear()
})

const passSeconds = async (seconds: number): Promise<void> => {
  await act(() => vi.advanceTimersByTimeAsync(seconds * 1000))
}

const everyReadAnswers = async (): Promise<void> => {
  await passSeconds(1)
  await passSeconds(1)
  await passSeconds(1)
}

const lessonOneToStudy: LearnerOverview = {
  ...knownLearner,
  lessons: [
    {
      id: 'lesson-1',
      theme: 'At home',
      isStudied: false,
      isRetained: false,
      words: [],
      enteringWordCount: 5,
    },
  ],
  nextStep: { kind: 'lessonToStudy', lessonId: 'lesson-1', text: null },
}

const learningAnswers: Readonly<Record<string, unknown>> = {
  '/learner': lessonOneToStudy,
  '/reviews': { due: [], readFirst: [], nextDueAt: null, readAt: knownLearner.readAt },
  '/placement': { kind: 'offered' },
  '/frames': { words: [] },
}

const servingAnAccount = (isSignedInAtFirst: boolean): ReadonlyArray<string> => {
  const asked: string[] = []
  let isSignedIn = isSignedInAtFirst
  vi.stubGlobal('fetch', async (path: string): Promise<Response> => {
    asked.push(path)
    if (path === '/auth/sign-up') {
      isSignedIn = true
    }
    if (path.startsWith('/auth/')) {
      return isSignedIn ? Response.json(knownPlayer) : new Response(null, { status: 401 })
    }
    const answer = learningAnswers[path]
    return answer === undefined
      ? Response.json({ kind: 'TownNotFound' }, { status: 404 })
      : Response.json(answer)
  })
  return asked
}

const gameReadsIn = (asked: ReadonlyArray<string>): ReadonlyArray<string> =>
  asked.filter((path) => /^\/(?:town|report)(?:\/|$)/.test(path))

it('a new account opens on Today with lesson 1 and is asked for no town', async () => {
  const asked = servingAnAccount(false)
  const router = renderAppAt('/sign-up', createApiClient(''))
  await everyReadAnswers()

  fireEvent.change(screen.getByLabelText(es.authEmail()), {
    target: { value: knownPlayer.email },
  })
  fireEvent.change(screen.getByLabelText(es.authPassword()), {
    target: { value: 'piedra-y-lodo' },
  })
  fireEvent.click(screen.getByRole('button', { name: es.authSignUpSubmit() }))
  await everyReadAnswers()

  expect(screen.getByRole('button', { name: es.lessonsLessonStudy({ number: 1 }) })).toBeDefined()
  expect(router.state.location.pathname).toBe('/')
  expect(screen.queryByRole('textbox')).toBeNull()
  expect(gameReadsIn(asked)).toEqual([])
})

it.each([
  '/',
  '/learn',
  '/learn/lessons/lesson-1',
  '/learn/texts/text-1',
  '/reviews',
  '/placement',
  '/me',
])('a signed-in load asks for neither `/town` nor `/report`: %s', async (path) => {
  const asked = servingAnAccount(true)
  renderAppAt(path, createApiClient(''))
  await everyReadAnswers()

  expect(asked).toContain('/learner')
  expect(gameReadsIn(asked)).toEqual([])
})
