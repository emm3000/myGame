import { es } from '@mygame/catalog'
import type { KeepGoingFrames, NextStep } from '@mygame/contracts'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { expect, it, onTestFinished, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { type RenderOptions, renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, knownTown, stubApiClient } from '../auth/stubApiClient.testSupport'
import type { AppRouter } from '../router'
import { fakeBrowserVoice } from '../voice/fakeBrowserVoice.testSupport'
import {
  anotherOpenTab,
  fakeRecorderPorts,
  takeSaying,
} from '../voice/fakeRecorderPorts.testSupport'

const riverText = 'I live by the river.'

const boatText = 'The boat is here.'

type Frame = KeepGoingFrames['words'][number]['frames'][number]

const riverFrame: Frame = [
  { text: 'I live by the ', support: null, isReadWord: false },
  {
    text: 'river',
    support: { shown: 'onTap', text: 'río', language: 'es' },
    isReadWord: true,
  },
  { text: '.', support: null, isReadWord: false },
]

const boatFrame: Frame = [{ text: boatText, support: null, isReadWord: false }]

const framesOf = (...frames: ReadonlyArray<Frame>): KeepGoingFrames => ({
  words: frames.map((frame, index) => ({ wordId: `word-${index}`, frames: [frame] })),
})

const caughtUp: NextStep = { kind: 'caughtUp', reason: 'lessonsDone', goal: null, text: null }

const servingReadMore = (overrides: Partial<ApiClient> = {}): ApiClient =>
  stubApiClient({
    currentPlayer: async () => knownPlayer,
    town: async () => ({ ok: true, value: { ...knownTown, nextStep: caughtUp } }),
    keepGoingFrames: async () => ({ ok: true, value: framesOf(riverFrame, boatFrame) }),
    ...overrides,
  })

const sayLinks = (): ReadonlyArray<HTMLElement> =>
  screen.queryAllByRole('button', { name: es.todaySentenceSay() })

const openToday = async (
  options: RenderOptions = {},
  apiClient: ApiClient = servingReadMore(),
): Promise<AppRouter> => {
  const router = renderAppAt('/', apiClient, options)
  await screen.findByRole('region', { name: es.todayKeepGoing() })
  return router
}

const tap = (button: HTMLElement): Promise<void> => act(async () => void fireEvent.click(button))

const sentenceOf = (text: string): HTMLElement => {
  const paragraph = screen
    .getAllByRole('paragraph')
    .find(({ lang, textContent }) => lang === 'en' && textContent === text)
  if (paragraph?.parentElement == null) {
    throw new Error(`Read more does not list "${text}"`)
  }
  return paragraph.parentElement
}

const tapSay = (text: string): Promise<void> =>
  tap(within(sentenceOf(text)).getByRole('button', { name: es.todaySentenceSay() }))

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
  await openToday()

  expect(sayLinks()).toHaveLength(2)
  expect([controlsUnder(riverText), controlsUnder(boatText)]).toEqual([[], []])
})

it('opens Listen and Record under the sentence whose Say it is tapped', async () => {
  await openToday()

  await tapSay(boatText)

  expect([controlsUnder(riverText), controlsUnder(boatText)]).toEqual([[], listenAndRecord])
})

const buttonUnder = (text: string, name: string): HTMLElement =>
  within(sentenceOf(text)).getByRole('button', { name })

const tapUnder = (text: string, name: string): Promise<void> => tap(buttonUnder(text, name))

const isSayExpanded = (text: string): string | null =>
  buttonUnder(text, es.todaySentenceSay()).getAttribute('aria-expanded')

it('says which Say it is open', async () => {
  await openToday()

  await tapSay(riverText)

  expect([isSayExpanded(riverText), isSayExpanded(boatText)]).toEqual(['true', 'false'])
})

it('closes the controls at a second tap on Say it', async () => {
  await openToday()
  await tapSay(riverText)

  await tapSay(riverText)

  expect(controlsUnder(riverText)).toEqual([])
})

it('closes the first sentence when a second one opens', async () => {
  await openToday()
  await tapSay(riverText)

  await tapSay(boatText)

  expect([controlsUnder(riverText), controlsUnder(boatText)]).toEqual([[], listenAndRecord])
})

it('plays no sound when a sentence opens', async () => {
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  const recorderPorts = fakeRecorderPorts({ keptTakes: [[riverText, takeSaying('river')]] })
  await openToday({ browserVoice, recorderPorts })

  await tapSay(riverText)

  expect([browserVoice.saidLines, recorderPorts.playing()]).toEqual([[], undefined])
})

it('says the sentence alone at Listen', async () => {
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  await openToday({ browserVoice })
  await tapSay(riverText)

  await tapUnder(riverText, es.schoolLessonWordListen())

  expect(browserVoice.saidLines).toEqual([riverText])
})

const riverLesson: (typeof knownTown.lessons)[number] = {
  id: 'lesson-1',
  theme: 'Home',
  durationSeconds: 300,
  requiredSchoolLevel: 1,
  skill: { resource: 'food', ratePercent: 5 },
  isStudied: true,
  words: [
    {
      wordId: 'word-0',
      standing: 'recognize',
      reading: { word: 'river', frame: [{ text: riverText, support: null }] },
      support: { shown: 'beside', text: 'río', language: 'es' },
    },
  ],
  enteringWordCount: 1,
}

it("plays at Read more the take made at the lesson's word reading", async () => {
  const lessonTake = takeSaying('river')
  const recorderPorts = fakeRecorderPorts({ recordings: [lessonTake] })
  const servingLesson = servingReadMore({
    town: async () => ({
      ok: true,
      value: { ...knownTown, nextStep: caughtUp, lessons: [riverLesson] },
    }),
  })
  const router = renderAppAt('/learn/lessons/lesson-1', servingLesson, { recorderPorts })
  await tap(await screen.findByRole('button', { name: es.schoolLessonWordRecord() }))
  await tap(await screen.findByRole('button', { name: es.schoolLessonWordRecordStop() }))
  await act(() => router.navigate({ href: '/' }))
  await screen.findByRole('region', { name: es.todayKeepGoing() })
  await tapSay(riverText)

  await tapUnder(riverText, es.schoolLessonWordTakePlay())

  expect(recorderPorts.playing()).toBe(lessonTake)
})

it('offers no Play yours under a sentence never recorded', async () => {
  const recorderPorts = fakeRecorderPorts({ keptTakes: [[riverText, takeSaying('river')]] })
  await openToday({ recorderPorts })

  await tapSay(boatText)

  expect(controlsUnder(boatText)).toEqual(listenAndRecord)
})

it.each([
  ['a second sentence opens', boatText],
  ['its sentence closes', riverText],
])('keeps the running take when %s', async (_, nextSaid) => {
  const recorderPorts = fakeRecorderPorts()
  await openToday({ recorderPorts })
  await tapSay(riverText)
  await tapUnder(riverText, es.schoolLessonWordRecord())

  await tapSay(nextSaid)

  expect(recorderPorts.isMicrophoneHeld()).toBe(false)
  expect([...recorderPorts.keptTakes.keys()]).toEqual([riverText])
})

it.each([
  ['a second sentence opens', boatText],
  ['its sentence closes', riverText],
])('stops the voice when %s', async (_, nextSaid) => {
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  await openToday({ browserVoice })
  await tapSay(riverText)
  await tapUnder(riverText, es.schoolLessonWordListen())
  const wasSpeaking = browserVoice.isSpeaking()

  await tapSay(nextSaid)

  expect([wasSpeaking, browserVoice.isSpeaking()]).toEqual([true, false])
})

it('leaves the open sentence open at a word tap', async () => {
  await openToday()
  await tapSay(boatText)

  await tapUnder(riverText, 'river')

  expect([controlsUnder(riverText), controlsUnder(boatText)]).toEqual([[], listenAndRecord])
})

it('leaves a running take recording at a word tap', async () => {
  const recorderPorts = fakeRecorderPorts()
  await openToday({ recorderPorts })
  await tapSay(riverText)
  await tapUnder(riverText, es.schoolLessonWordRecord())

  await tapUnder(riverText, 'river')

  expect(recorderPorts.isMicrophoneHeld()).toBe(true)
})

const servingFrames = (
  first: KeepGoingFrames,
): {
  readonly apiClient: ApiClient
  readonly rereadAs: (frames: KeepGoingFrames) => Promise<void>
} => {
  const keepGoingFrames = vi.fn<ApiClient['keepGoingFrames']>()
  keepGoingFrames.mockResolvedValue({ ok: true, value: first })
  return {
    apiClient: servingReadMore({ keepGoingFrames }),
    rereadAs: (frames) => {
      keepGoingFrames.mockResolvedValue({ ok: true, value: frames })
      return act(async () => void fireEvent.focus(window))
    },
  }
}

it('keeps the sentence open when a reread lists it at another place', async () => {
  const { apiClient, rereadAs } = servingFrames(framesOf(riverFrame, boatFrame))
  await openToday({}, apiClient)
  await tapSay(boatText)

  await rereadAs(framesOf(boatFrame, riverFrame))

  expect([controlsUnder(boatText), controlsUnder(riverText)]).toEqual([listenAndRecord, []])
})

it('opens nothing when a sentence a reread dropped is listed again', async () => {
  const { apiClient, rereadAs } = servingFrames(framesOf(riverFrame, boatFrame))
  await openToday({}, apiClient)
  await tapSay(boatText)
  await rereadAs(framesOf(riverFrame))

  await rereadAs(framesOf(riverFrame, boatFrame))

  expect([controlsUnder(riverText), controlsUnder(boatText)]).toEqual([[], []])
})

it('leaves a running take recording when a reread changes nothing', async () => {
  const recorderPorts = fakeRecorderPorts()
  const { apiClient, rereadAs } = servingFrames(framesOf(riverFrame, boatFrame))
  await openToday({ recorderPorts }, apiClient)
  await tapSay(boatText)
  await tapUnder(boatText, es.schoolLessonWordRecord())

  await rereadAs(framesOf(riverFrame, boatFrame))

  expect(recorderPorts.isMicrophoneHeld()).toBe(true)
})

it('offers Play yours for the take a changed list ended', async () => {
  const { apiClient, rereadAs } = servingFrames(framesOf(riverFrame, boatFrame))
  await openToday({}, apiClient)
  await tapSay(boatText)
  await tapUnder(boatText, es.schoolLessonWordRecord())

  await rereadAs(framesOf(boatFrame))

  expect(controlsUnder(boatText)).toEqual([...listenAndRecord, es.schoolLessonWordTakePlay()])
})

it('keeps the running take when the player leaves Today', async () => {
  const recorderPorts = fakeRecorderPorts()
  const router = await openToday({ recorderPorts })
  await tapSay(riverText)
  await tapUnder(riverText, es.schoolLessonWordRecord())

  await act(() => router.navigate({ href: '/me' }))

  expect(recorderPorts.isMicrophoneHeld()).toBe(false)
  expect([...recorderPorts.keptTakes.keys()]).toEqual([riverText])
})

it('keeps the running take when Read more leaves Today', async () => {
  const recorderPorts = fakeRecorderPorts()
  const { apiClient, rereadAs } = servingFrames(framesOf(riverFrame))
  await openToday({ recorderPorts }, apiClient)
  await tapSay(riverText)
  await tapUnder(riverText, es.schoolLessonWordRecord())

  await rereadAs({ words: [] })

  expect(sayLinks()).toEqual([])
  expect(recorderPorts.isMicrophoneHeld()).toBe(false)
  expect([...recorderPorts.keptTakes.keys()]).toEqual([riverText])
})

it('stops the voice when the player leaves Today', async () => {
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  const router = await openToday({ browserVoice })
  await tapSay(riverText)
  await tapUnder(riverText, es.schoolLessonWordListen())
  const wasSpeaking = browserVoice.isSpeaking()

  await act(() => router.navigate({ href: '/me' }))

  expect([wasSpeaking, browserVoice.isSpeaking()]).toEqual([true, false])
})

it('starts no take when the microphone is allowed after the player left Today', async () => {
  let allow = (): void => undefined
  const permission = new Promise<void>((settle) => {
    allow = settle
  })
  const recorderPorts = fakeRecorderPorts({ permission })
  const router = await openToday({ recorderPorts })
  await tapSay(riverText)
  await tapUnder(riverText, es.schoolLessonWordRecord())
  await act(() => router.navigate({ href: '/me' }))

  await act(async () => allow())

  expect([recorderPorts.asked(), recorderPorts.isMicrophoneHeld()]).toEqual([1, false])
  expect(recorderPorts.keptTakes.size).toBe(0)
})

const denialsAnnounced = (): ReadonlyArray<Element> =>
  [...document.querySelectorAll('main [aria-live="polite"] [lang]')].filter(
    ({ textContent }) => textContent === es.schoolLessonWordRecordDenied(),
  )

it('keeps Record blocked at the next sentence after a denial', async () => {
  await openToday({ recorderPorts: fakeRecorderPorts({ refusal: 'denied' }) })
  await tapSay(riverText)
  await tapUnder(riverText, es.schoolLessonWordRecord())

  await tapSay(boatText)

  const record = buttonUnder(boatText, es.schoolLessonWordRecord())
  expect(record.getAttribute('aria-disabled')).toBe('true')
})

it('announces a denied microphone once, not again at the next sentence', async () => {
  await openToday({ recorderPorts: fakeRecorderPorts({ refusal: 'denied' }) })
  await tapSay(riverText)
  await tapUnder(riverText, es.schoolLessonWordRecord())
  const announcedAtDenial = denialsAnnounced()

  await tapSay(boatText)

  expect(announcedAtDenial).toHaveLength(1)
  expect(denialsAnnounced()[0]).toBe(announcedAtDenial[0])
})

const sentencesBroughtIntoView = (): ReadonlyArray<string | null> => {
  const shown: Array<string | null> = []
  const scrollIntoView = vi
    .spyOn(HTMLElement.prototype, 'scrollIntoView')
    .mockImplementation(function (this: HTMLElement) {
      shown.push(within(this).getAllByRole('paragraph')[0]?.textContent ?? null)
    })
  onTestFinished(() => scrollIntoView.mockRestore())
  return shown
}

it('brings the sentence that opens into view', async () => {
  const shown = sentencesBroughtIntoView()
  await openToday()

  await tapSay(boatText)

  expect(shown).toEqual([boatText])
})

it('brings the open sentence into view again when its kept take arrives', async () => {
  const shown = sentencesBroughtIntoView()
  const recorderPorts = fakeRecorderPorts({ keptTakes: [[boatText, takeSaying('boat')]] })
  await openToday({ recorderPorts })

  await tapSay(boatText)

  expect(shown).toEqual([boatText, boatText])
})

const recordUnder = async (text: string): Promise<void> => {
  await tapUnder(text, es.schoolLessonWordRecord())
  await tapUnder(text, es.schoolLessonWordRecordStop())
}

it('brings the open sentence into view again when its first take ends', async () => {
  const shown = sentencesBroughtIntoView()
  await openToday()
  await tapSay(boatText)

  await recordUnder(boatText)

  expect(shown).toEqual([boatText, boatText])
})

it('brings the open sentence into view again when the microphone is denied', async () => {
  const shown = sentencesBroughtIntoView()
  await openToday({ recorderPorts: fakeRecorderPorts({ refusal: 'denied' }) })
  await tapSay(boatText)

  await tapUnder(boatText, es.schoolLessonWordRecord())

  expect(shown).toEqual([boatText, boatText])
})

it.each([
  ['changes nothing', framesOf(riverFrame, boatFrame)],
  ['lists the open sentence at another place', framesOf(boatFrame, riverFrame)],
])('scrolls nothing when a reread %s', async (_, reread) => {
  const shown = sentencesBroughtIntoView()
  const recorderPorts = fakeRecorderPorts({ keptTakes: [[boatText, takeSaying('boat')]] })
  const { apiClient, rereadAs } = servingFrames(framesOf(riverFrame, boatFrame))
  await openToday({ recorderPorts }, apiClient)
  await tapSay(boatText)
  const shownAtOpening = [...shown]

  await rereadAs(reread)

  expect(controlsUnder(boatText)).toContain(es.schoolLessonWordTakePlay())
  expect(shown).toEqual(shownAtOpening)
})

it('scrolls nothing when the take of a closed sentence is kept', async () => {
  const shown = sentencesBroughtIntoView()
  let close = (): void => undefined
  const closing = new Promise<void>((settle) => {
    close = settle
  })
  const recorderPorts = fakeRecorderPorts({ closing })
  await openToday({ recorderPorts })
  await tapSay(boatText)
  await recordUnder(boatText)
  await tapSay(boatText)

  await act(async () => close())

  expect([...recorderPorts.keptTakes.keys()]).toEqual([boatText])
  expect(shown).toEqual([boatText])
})

it.each<[string, (router: AppRouter) => Promise<void>]>([
  ['closes the sentence', () => tapSay(riverText)],
  ['opens a second sentence', () => tapSay(boatText)],
  ['leaves Today', (router) => act(() => router.navigate({ href: '/me' }))],
])('plays nothing when the player %s while Play yours closes the take', async (_, goOn) => {
  let close = (): void => undefined
  const closing = new Promise<void>((settle) => {
    close = settle
  })
  const keptTakes = [[riverText, takeSaying('older')]] as const
  const recorderPorts = fakeRecorderPorts({ closing, keptTakes })
  const router = await openToday({ recorderPorts })
  await tapSay(riverText)
  await tapUnder(riverText, es.schoolLessonWordRecord())
  await tapUnder(riverText, es.schoolLessonWordTakePlay())
  await goOn(router)

  await act(async () => close())

  expect([recorderPorts.isMicrophoneHeld(), recorderPorts.playing()]).toEqual([false, undefined])
})

it('scrolls nothing when another tab deletes the takes', async () => {
  const shown = sentencesBroughtIntoView()
  const recorderPorts = fakeRecorderPorts({ keptTakes: [[boatText, takeSaying('boat')]] })
  await openToday({ recorderPorts })
  await tapSay(boatText)
  const shownAtOpening = [...shown]

  await act(async () => anotherOpenTab(recorderPorts).otherTabs.tellTakesDeleted())

  expect(controlsUnder(boatText)).toEqual(listenAndRecord)
  expect(shown).toEqual(shownAtOpening)
})

it('asks the api nothing to listen, record or play', async () => {
  const asked: string[] = []
  const recordingClient = new Proxy(servingReadMore(), {
    get: (client, name, receiver) => {
      asked.push(String(name))
      return Reflect.get(client, name, receiver)
    },
  })
  const recorderPorts = fakeRecorderPorts()
  await openToday({ recorderPorts }, recordingClient)
  const askedToDraw = [...asked]

  await tapSay(riverText)
  await tapUnder(riverText, es.schoolLessonWordListen())
  await tapUnder(riverText, es.schoolLessonWordRecord())
  await tapUnder(riverText, es.schoolLessonWordRecordStop())
  await tapUnder(riverText, es.schoolLessonWordTakePlay())

  expect(recorderPorts.playing()).toBeDefined()
  expect(asked).toEqual(askedToDraw)
})
