import { es } from '@mygame/catalog'
import type { OpenText } from '@mygame/contracts'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { type RenderOptions, renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, knownTown, stubApiClient } from '../auth/stubApiClient.testSupport'
import {
  neverAnswering,
  revealSeconds,
  skeletonBlocks,
} from '../design-system/loadingSkeleton.testSupport'
import type { AppRouter } from '../router'
import { fakeBrowserVoice } from '../voice/fakeBrowserVoice.testSupport'
import { fakeRecorderPorts } from '../voice/fakeRecorderPorts.testSupport'

const readAt = Date.parse(knownTown.readAt)

beforeEach(() => {
  vi.useFakeTimers({ now: readAt })
})

afterEach(() => {
  vi.useRealTimers()
})

const passSeconds = async (seconds: number): Promise<void> => {
  await act(() => vi.advanceTimersByTimeAsync(seconds * 1000))
}

const firstText: OpenText = {
  id: 'text-1',
  title: 'A New Course',
  sentences: [
    [
      { text: 'I live in a little old ', support: null },
      { text: 'house', support: { shown: 'beside', text: 'casa', language: 'es' } },
      { text: ' by the river.', support: null },
    ],
    [
      { text: 'This fall I started a ', support: null },
      { text: 'course', support: { shown: 'onTap', text: 'curso', language: 'es' } },
      { text: ' at the school.', support: null },
    ],
    [
      { text: 'We read the ', support: null },
      {
        text: 'news',
        support: {
          shown: 'onTap',
          text: 'new information about something that has just happened',
          language: 'en',
        },
      },
      { text: ' together.', support: null },
    ],
  ],
}

const regionControlledBy = (word: HTMLElement): HTMLElement | null =>
  screen
    .getAllByRole('status')
    .find((region) => region.id === word.getAttribute('aria-controls')) ?? null

const answeringText: ApiClient['text'] = async () => ({
  ok: true,
  value: { kind: 'open', text: firstText },
})

const clientWith = (text: ApiClient['text']): ApiClient =>
  stubApiClient({ currentPlayer: async () => knownPlayer, text })

const showText = async (
  textId: string,
  text: ApiClient['text'] = answeringText,
  options: RenderOptions = {},
): Promise<AppRouter> => {
  const router = renderAppAt(`/learn/texts/${textId}`, clientWith(text), options)
  await passSeconds(0)
  return router
}

it('reads the text it opens by its id', async () => {
  const asked: Array<string> = []
  await showText('text-1', async (textId) => {
    asked.push(textId)
    return { ok: true, value: { kind: 'open', text: firstText } }
  })

  expect(asked).toEqual(['text-1'])
})

it('shows the text under its title', async () => {
  await showText('text-1')

  expect(screen.getByRole('heading', { level: 1, name: 'A New Course' })).toBeDefined()
  expect(screen.getByText(/by the river\./).getAttribute('lang')).toBe('en')
})

it('shows a word under 7 days with its gloss beside it', async () => {
  await showText('text-1')

  const gloss = screen.getByText('casa')
  expect(gloss.getAttribute('lang')).toBe('es')
  expect(screen.queryByRole('button', { name: 'house' })).toBeNull()
})

it("shows a stable word's gloss on tap", async () => {
  await showText('text-1')
  const word = screen.getByRole('button', { name: 'course' })

  expect(screen.queryByText('curso')).toBeNull()

  fireEvent.click(word)
  await passSeconds(0)

  expect(screen.getByText('curso').getAttribute('lang')).toBe('es')
  expect(word.getAttribute('aria-expanded')).toBe('true')
})

it('keeps the live region of a tapped word mounted and empty before the tap', async () => {
  await showText('text-1')
  const word = screen.getByRole('button', { name: 'course' })
  const region = regionControlledBy(word)

  expect(region?.getAttribute('aria-live')).toBe('polite')
  expect(region?.textContent).toBe('')

  fireEvent.click(word)
  await passSeconds(0)

  expect(regionControlledBy(word)).toBe(region)
  expect(region?.textContent).toBe('curso')
})

it("shows a stable word's English definition on tap", async () => {
  await showText('text-1')
  const word = screen.getByRole('button', { name: 'news' })

  fireEvent.click(word)
  await passSeconds(0)

  const definition = screen.getByText('new information about something that has just happened')
  expect(definition.getAttribute('lang')).toBe('en')
  expect(regionControlledBy(word)?.contains(definition)).toBe(true)
})

it('shows the skeleton under the school title while the text read waits', async () => {
  await showText('text-1', neverAnswering)

  await passSeconds(revealSeconds)

  expect(screen.getByRole('heading', { level: 1, name: es.shellNavigationLearn() })).toBeDefined()
  expect(skeletonBlocks().length).toBeGreaterThan(0)
})

it('closes the support on a second tap of its word', async () => {
  await showText('text-1')
  const word = screen.getByRole('button', { name: 'course' })

  fireEvent.click(word)
  await passSeconds(0)
  fireEvent.click(word)
  await passSeconds(0)

  expect(screen.queryByText('curso')).toBeNull()
  expect(word.getAttribute('aria-expanded')).toBe('false')
})

it('sends no request on a tap', async () => {
  const calls: Array<string> = []
  const recording = new Proxy(clientWith(answeringText), {
    get: (target, name, receiver) => {
      calls.push(String(name))
      return Reflect.get(target, name, receiver)
    },
  })
  renderAppAt('/learn/texts/text-1', recording)
  await passSeconds(0)
  const callsBeforeTap = calls.length

  fireEvent.click(screen.getByRole('button', { name: 'course' }))
  await passSeconds(0)

  expect(calls.slice(callsBeforeTap)).toEqual([])
})

it('says there is nothing to read for a text the stage has not reached', async () => {
  await showText('text-9', async () => ({ ok: true, value: { kind: 'notOpen' } }))

  expect(screen.getByText(es.schoolLessonNothingToRead())).toBeDefined()
})

it('opens a text for a player with no town', async () => {
  renderAppAt(
    '/learn/texts/text-1',
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      town: async () => ({ ok: false, refusal: 'TownNotFound' }),
      text: answeringText,
    }),
  )
  await passSeconds(0)

  expect(screen.getByRole('heading', { level: 1, name: 'A New Course' })).toBeDefined()
})

it('reads the text again from the retry after a failed read', async () => {
  const answers: Array<Awaited<ReturnType<ApiClient['text']>>> = [
    { ok: false, refusal: 'Unexpected' },
    { ok: true, value: { kind: 'open', text: firstText } },
  ]
  await showText('text-1', async () => answers.shift() ?? { ok: false, refusal: 'Unexpected' })

  fireEvent.click(screen.getByRole('button', { name: es.townTryAgain() }))
  await passSeconds(0)

  expect(screen.getByRole('heading', { level: 1, name: 'A New Course' })).toBeDefined()
})

const houseText = 'I live in a little old house casa by the river.'

const courseText = 'This fall I started a course at the school.'

const newsText = 'We read the news together.'

const drawnTexts = [houseText, courseText, newsText]

const sentenceOf = (text: string): HTMLElement => {
  const paragraph = screen
    .getAllByRole('paragraph')
    .find(({ lang, textContent }) => lang === 'en' && textContent === text)
  if (paragraph?.parentElement == null) {
    throw new Error(`The text does not draw "${text}"`)
  }
  return paragraph.parentElement
}

const tapUnder = async (text: string, name: string): Promise<void> => {
  fireEvent.click(within(sentenceOf(text)).getByRole('button', { name }))
  await passSeconds(0)
}

const tapSay = (text: string): Promise<void> => tapUnder(text, es.todaySentenceSay())

const voiceButtonNames = [
  es.schoolLessonWordListen(),
  es.schoolLessonWordRecord(),
  es.schoolLessonWordRecordStop(),
  es.schoolLessonWordTakePlay(),
]

const controlsUnder = (text: string): ReadonlyArray<string> =>
  voiceButtonNames.filter(
    (name) => within(sentenceOf(text)).queryByRole('button', { name }) !== null,
  )

const listenAndRecord = [es.schoolLessonWordListen(), es.schoolLessonWordRecord()]

it('draws a Say it under each sentence, with no control open', async () => {
  await showText('text-1')

  const sayLinksUnder = drawnTexts.map(
    (text) =>
      within(sentenceOf(text)).queryAllByRole('button', { name: es.todaySentenceSay() }).length,
  )
  expect(sayLinksUnder).toEqual([1, 1, 1])
  expect(drawnTexts.map((text) => controlsUnder(text))).toEqual([[], [], []])
})

it('closes the first sentence when a second one opens', async () => {
  await showText('text-1')
  await tapSay(courseText)

  await tapSay(newsText)

  expect(drawnTexts.map((text) => controlsUnder(text))).toEqual([[], [], listenAndRecord])
})

it('says the sentence alone at Listen, without the gloss beside its word', async () => {
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  await showText('text-1', answeringText, { browserVoice })
  await tapSay(houseText)

  await tapUnder(houseText, es.schoolLessonWordListen())

  expect(browserVoice.saidLines).toEqual(['I live in a little old house by the river.'])
})

it('leaves a running take recording at a word tap', async () => {
  const recorderPorts = fakeRecorderPorts()
  await showText('text-1', answeringText, { recorderPorts })
  await tapSay(courseText)
  await tapUnder(courseText, es.schoolLessonWordRecord())

  await tapUnder(courseText, 'course')

  expect(screen.getByText('curso')).toBeDefined()
  expect(recorderPorts.isMicrophoneHeld()).toBe(true)
})

const secondText: OpenText = {
  id: 'text-2',
  title: 'The Boat',
  sentences: [[{ text: 'The boat is here.', support: null }]],
}

const answeringTextById: ApiClient['text'] = async (textId) => ({
  ok: true,
  value: { kind: 'open', text: textId === secondText.id ? secondText : firstText },
})

it.each([
  ['the player leaves the text', '/me'],
  ['another text takes its place', '/learn/texts/text-2'],
])('keeps the running take when %s', async (_, href) => {
  const recorderPorts = fakeRecorderPorts()
  const router = await showText('text-1', answeringTextById, { recorderPorts })
  await tapSay(courseText)
  await tapUnder(courseText, es.schoolLessonWordRecord())
  const wasRecording = recorderPorts.isMicrophoneHeld()

  await act(() => router.navigate({ href }))
  await passSeconds(0)

  expect([wasRecording, recorderPorts.isMicrophoneHeld()]).toEqual([true, false])
  expect([...recorderPorts.keptTakes.keys()]).toEqual([courseText])
})

it('offers Play yours for a kept take when the text is opened again', async () => {
  const router = await showText('text-1')
  await tapSay(courseText)
  await tapUnder(courseText, es.schoolLessonWordRecord())
  await tapUnder(courseText, es.schoolLessonWordRecordStop())
  await act(() => router.navigate({ href: '/me' }))
  await act(() => router.navigate({ href: '/learn/texts/text-1' }))
  await passSeconds(0)

  await tapSay(courseText)

  expect(controlsUnder(courseText)).toEqual([...listenAndRecord, es.schoolLessonWordTakePlay()])
})
