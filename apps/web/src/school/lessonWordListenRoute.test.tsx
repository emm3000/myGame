import { es } from '@mygame/catalog'
import type { TownOverview } from '@mygame/contracts'
import { act, fireEvent, screen } from '@testing-library/react'
import { expect, it } from 'vitest'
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
  ],
  enteringWordCount: 1,
}

const servingHomeLesson = (overrides: Partial<ApiClient> = {}): ApiClient =>
  stubApiClient({
    currentPlayer: async () => knownPlayer,
    town: async () => ({ ok: true, value: { ...knownTown, lessons: [homeLesson] } }),
    report: async () => ({
      ok: true,
      value: {
        dueCount: 0,
        due: [],
        readFirst: [],
        nextDueAt: null,
        readAt: knownTown.readAt,
        news: [],
      },
    }),
    ...overrides,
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
