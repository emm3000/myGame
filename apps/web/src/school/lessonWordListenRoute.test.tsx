import { es } from '@mygame/catalog'
import type { TownOverview } from '@mygame/contracts'
import { act, fireEvent, screen } from '@testing-library/react'
import { afterEach, expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, knownTown, stubApiClient } from '../auth/stubApiClient.testSupport'
import { fakeBrowserVoice } from '../voice/fakeBrowserVoice.testSupport'

const homeLesson: TownOverview['lessons'][number] = {
  id: 'lesson-1',
  theme: 'Home',
  durationSeconds: 300,
  requiredSchoolLevel: 1,
  skill: { resource: 'food', ratePercent: 5 },
  isStudied: true,
  words: [
    {
      wordId: 'id-home',
      standing: 'recognize',
      reading: {
        word: 'home',
        frame: [
          { text: 'This is ', support: null },
          { text: 'my home.', support: null },
        ],
      },
      support: { shown: 'beside', text: 'casa', language: 'es' },
    },
    {
      wordId: 'id-town',
      standing: 'recognize',
      reading: { word: 'town', frame: [{ text: 'I like this town.', support: null }] },
      support: { shown: 'beside', text: 'pueblo', language: 'es' },
    },
  ],
  enteringWordCount: 2,
}

const servingHomeLesson = (overrides: Partial<ApiClient> = {}): ApiClient =>
  stubApiClient({
    currentPlayer: async () => knownPlayer,
    town: async () => ({ ok: true, value: { ...knownTown, lessons: [homeLesson] } }),
    ...overrides,
  })

afterEach(() => {
  vi.useRealTimers()
})

const listenButton = (): Promise<HTMLElement> =>
  screen.findByRole('button', { name: es.schoolLessonWordListen() })

it('says the word, then its frame', async () => {
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  renderAppAt('/learn/lessons/lesson-1', servingHomeLesson(), { browserVoice })

  fireEvent.click(await listenButton())

  expect(browserVoice.saidLines).toEqual(['home', 'This is my home.'])
})

it('draws Listen blocked with its reason when the browser has no voice for it', async () => {
  const browserVoice = fakeBrowserVoice({ canSpeak: false })
  renderAppAt('/learn/lessons/lesson-1', servingHomeLesson(), { browserVoice })

  const listen = await listenButton()
  fireEvent.click(listen)

  expect(listen.getAttribute('aria-disabled')).toBe('true')
  expect(screen.getByText(es.schoolLessonWordListenBlocked())).toBeDefined()
  expect(browserVoice.saidLines).toEqual([])
})

it('opens Listen when the voice list arrives late', async () => {
  const browserVoice = fakeBrowserVoice({ canSpeak: false })
  renderAppAt('/learn/lessons/lesson-1', servingHomeLesson(), { browserVoice })
  const listen = await listenButton()

  act(() => browserVoice.gainVoice())

  expect(listen.getAttribute('aria-disabled')).toBeNull()
  expect(screen.queryByText(es.schoolLessonWordListenBlocked())).toBeNull()
})

it('asks the api nothing to speak', async () => {
  const asked: string[] = []
  const recordingClient = new Proxy(servingHomeLesson(), {
    get: (client, name, receiver) => {
      asked.push(String(name))
      return Reflect.get(client, name, receiver)
    },
  })
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  renderAppAt('/learn/lessons/lesson-1', recordingClient, { browserVoice })
  const listen = await listenButton()
  const askedToDraw = [...asked]

  await act(async () => fireEvent.click(listen))

  expect(browserVoice.saidLines).not.toEqual([])
  expect(asked).toEqual(askedToDraw)
})

it('stops the voice when Next word takes its frame off the screen', async () => {
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  renderAppAt('/learn/lessons/lesson-1', servingHomeLesson(), { browserVoice })
  fireEvent.click(await listenButton())
  const wasSpeaking = browserVoice.isSpeaking()

  fireEvent.click(await screen.findByRole('button', { name: /Siguiente|Next/ }))
  await screen.findByText('I like this town.')

  expect([wasSpeaking, browserVoice.isSpeaking()]).toEqual([true, false])
})

it('stops the voice when the player leaves the screen', async () => {
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  const router = renderAppAt('/learn/lessons/lesson-1', servingHomeLesson(), { browserVoice })
  fireEvent.click(await listenButton())
  const wasSpeaking = browserVoice.isSpeaking()

  await act(() => router.navigate({ href: '/learn' }))

  expect(screen.queryByText('This is my home.')).toBeNull()
  expect([wasSpeaking, browserVoice.isSpeaking()]).toEqual([true, false])
})

it('keeps speaking through a re-read that keeps the word', async () => {
  vi.useFakeTimers()
  const town = vi.fn(servingHomeLesson().town)
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  renderAppAt('/learn/lessons/lesson-1', servingHomeLesson({ town }), { browserVoice })
  await act(() => vi.advanceTimersByTimeAsync(0))
  fireEvent.click(screen.getByRole('button', { name: es.schoolLessonWordListen() }))

  await act(() => vi.advanceTimersByTimeAsync(60_000))

  expect(town).toHaveBeenCalledTimes(2)
  expect(browserVoice.isSpeaking()).toBe(true)
})
