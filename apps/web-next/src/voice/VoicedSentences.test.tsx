import { es } from '@mygame/catalog'
import { act, fireEvent, render, screen, within } from '@testing-library/react'
import { expect, it, onTestFinished, vi } from 'vitest'
import { PlayerCopyProvider } from '@/copy/PlayerCopyProvider'
import { BrowserRecorderContext } from './BrowserRecorderContext'
import type { BrowserVoice } from './BrowserVoice'
import { BrowserVoiceContext } from './BrowserVoiceContext'
import { type BrowserRecorderPorts, createBrowserRecorder } from './createBrowserRecorder'
import { fakeBrowserVoice } from './fakeBrowserVoice.testSupport'
import { anotherOpenTab, fakeRecorderPorts, takeSaying } from './fakeRecorderPorts.testSupport'
import { VoicedSentences, type VoicedSentencesProps } from './VoicedSentences'

type Sentences = VoicedSentencesProps['sentences']

const riverText = 'I live by the river.'

const boatText = 'The boat is here.'

const river: Sentences[number] = [
  { text: 'I live by the ', support: null, isReadWord: false },
  {
    text: 'river',
    support: { shown: 'onTap', text: 'río', language: 'es' },
    isReadWord: true,
  },
  { text: '.', support: null, isReadWord: false },
]

const boat: Sentences[number] = [{ text: boatText, support: null, isReadWord: false }]

interface Devices {
  readonly browserVoice?: BrowserVoice
  readonly recorderPorts?: BrowserRecorderPorts
}

interface OpenSentences {
  readonly readAgainAs: (sentences: Sentences) => Promise<void>
  readonly leave: () => Promise<void>
}

const openSentences = ({
  browserVoice = fakeBrowserVoice({ canSpeak: true }),
  recorderPorts = fakeRecorderPorts(),
}: Devices = {}): OpenSentences => {
  const recorder = createBrowserRecorder(recorderPorts)
  const drawn = (sentences: Sentences) => (
    <PlayerCopyProvider scaffold="es" chromePhase="scaffold">
      <BrowserVoiceContext value={browserVoice}>
        <BrowserRecorderContext value={recorder}>
          <VoicedSentences sentences={sentences} />
        </BrowserRecorderContext>
      </BrowserVoiceContext>
    </PlayerCopyProvider>
  )
  const { rerender, unmount } = render(drawn([river, boat]))
  return {
    readAgainAs: (sentences) => act(async () => rerender(drawn(sentences))),
    leave: () => act(async () => unmount()),
  }
}

const sayLinks = (): ReadonlyArray<HTMLElement> =>
  screen.queryAllByRole('button', { name: es.todaySentenceSay() })

const tap = (button: HTMLElement): Promise<void> => act(async () => void fireEvent.click(button))

const sentenceOf = (text: string): HTMLElement => {
  const paragraph = screen
    .getAllByRole('paragraph')
    .find(({ lang, textContent }) => lang === 'en' && textContent === text)
  if (paragraph?.parentElement == null) {
    throw new Error(`no sentence says "${text}"`)
  }
  return paragraph.parentElement
}

const tapSay = (text: string): Promise<void> =>
  tap(within(sentenceOf(text)).getByRole('button', { name: es.todaySentenceSay() }))

const voiceButtonNames = [
  es.lessonsLessonWordListen(),
  es.lessonsLessonWordRecord(),
  es.lessonsLessonWordRecordStop(),
  es.lessonsLessonWordTakePlay(),
]

const controlsUnder = (text: string): ReadonlyArray<string> =>
  voiceButtonNames.filter(
    (name) => within(sentenceOf(text)).queryByRole('button', { name }) !== null,
  )

const listenAndRecord = [es.lessonsLessonWordListen(), es.lessonsLessonWordRecord()]

it('draws a Say it under each sentence, with no control open', () => {
  openSentences()

  expect(sayLinks()).toHaveLength(2)
  expect([controlsUnder(riverText), controlsUnder(boatText)]).toEqual([[], []])
})

it('opens Listen and Record under the sentence whose Say it is tapped', async () => {
  openSentences()

  await tapSay(boatText)

  expect([controlsUnder(riverText), controlsUnder(boatText)]).toEqual([[], listenAndRecord])
})

const buttonUnder = (text: string, name: string): HTMLElement =>
  within(sentenceOf(text)).getByRole('button', { name })

const tapUnder = (text: string, name: string): Promise<void> => tap(buttonUnder(text, name))

const isSayExpanded = (text: string): string | null =>
  buttonUnder(text, es.todaySentenceSay()).getAttribute('aria-expanded')

it('says which Say it is open', async () => {
  openSentences()

  await tapSay(riverText)

  expect([isSayExpanded(riverText), isSayExpanded(boatText)]).toEqual(['true', 'false'])
})

it('closes the controls at a second tap on Say it', async () => {
  openSentences()
  await tapSay(riverText)

  await tapSay(riverText)

  expect(controlsUnder(riverText)).toEqual([])
})

it('closes the first sentence when a second one opens', async () => {
  openSentences()
  await tapSay(riverText)

  await tapSay(boatText)

  expect([controlsUnder(riverText), controlsUnder(boatText)]).toEqual([[], listenAndRecord])
})

it('plays no sound when a sentence opens', async () => {
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  const recorderPorts = fakeRecorderPorts({ keptTakes: [[riverText, takeSaying('river')]] })
  openSentences({ browserVoice, recorderPorts })

  await tapSay(riverText)

  expect([browserVoice.saidLines, recorderPorts.playing()]).toEqual([[], undefined])
})

it('says the sentence alone at Listen', async () => {
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  openSentences({ browserVoice })
  await tapSay(riverText)

  await tapUnder(riverText, es.lessonsLessonWordListen())

  expect(browserVoice.saidLines).toEqual([riverText])
})

it('offers no Play yours under a sentence never recorded', async () => {
  const recorderPorts = fakeRecorderPorts({ keptTakes: [[riverText, takeSaying('river')]] })
  openSentences({ recorderPorts })

  await tapSay(boatText)

  expect(controlsUnder(boatText)).toEqual(listenAndRecord)
})

it.each([
  ['a second sentence opens', boatText],
  ['its sentence closes', riverText],
])('keeps the running take when %s', async (_, nextSaid) => {
  const recorderPorts = fakeRecorderPorts()
  openSentences({ recorderPorts })
  await tapSay(riverText)
  await tapUnder(riverText, es.lessonsLessonWordRecord())

  await tapSay(nextSaid)

  expect(recorderPorts.isMicrophoneHeld()).toBe(false)
  expect([...recorderPorts.keptTakes.keys()]).toEqual([riverText])
})

it.each([
  ['a second sentence opens', boatText],
  ['its sentence closes', riverText],
])('stops the voice when %s', async (_, nextSaid) => {
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  openSentences({ browserVoice })
  await tapSay(riverText)
  await tapUnder(riverText, es.lessonsLessonWordListen())
  const wasSpeaking = browserVoice.isSpeaking()

  await tapSay(nextSaid)

  expect([wasSpeaking, browserVoice.isSpeaking()]).toEqual([true, false])
})

it('leaves the open sentence open at a word tap', async () => {
  openSentences()
  await tapSay(boatText)

  await tapUnder(riverText, 'river')

  expect([controlsUnder(riverText), controlsUnder(boatText)]).toEqual([[], listenAndRecord])
})

it('leaves a running take recording at a word tap', async () => {
  const recorderPorts = fakeRecorderPorts()
  openSentences({ recorderPorts })
  await tapSay(riverText)
  await tapUnder(riverText, es.lessonsLessonWordRecord())

  await tapUnder(riverText, 'river')

  expect(recorderPorts.isMicrophoneHeld()).toBe(true)
})

it('keeps the sentence open when a later read lists it at another place', async () => {
  const { readAgainAs } = openSentences()
  await tapSay(boatText)

  await readAgainAs([boat, river])

  expect([controlsUnder(boatText), controlsUnder(riverText)]).toEqual([listenAndRecord, []])
})

it('opens nothing when a sentence a later read dropped is listed again', async () => {
  const { readAgainAs } = openSentences()
  await tapSay(boatText)
  await readAgainAs([river])

  await readAgainAs([river, boat])

  expect([controlsUnder(riverText), controlsUnder(boatText)]).toEqual([[], []])
})

it('leaves a running take recording when a later read changes nothing', async () => {
  const recorderPorts = fakeRecorderPorts()
  const { readAgainAs } = openSentences({ recorderPorts })
  await tapSay(boatText)
  await tapUnder(boatText, es.lessonsLessonWordRecord())

  await readAgainAs([river, boat])

  expect(recorderPorts.isMicrophoneHeld()).toBe(true)
})

it('offers Play yours for the take a changed list ended', async () => {
  const { readAgainAs } = openSentences()
  await tapSay(boatText)
  await tapUnder(boatText, es.lessonsLessonWordRecord())

  await readAgainAs([boat])

  expect(controlsUnder(boatText)).toEqual([...listenAndRecord, es.lessonsLessonWordTakePlay()])
})

it('keeps the running take when the player leaves', async () => {
  const recorderPorts = fakeRecorderPorts()
  const { leave } = openSentences({ recorderPorts })
  await tapSay(riverText)
  await tapUnder(riverText, es.lessonsLessonWordRecord())

  await leave()

  expect(recorderPorts.isMicrophoneHeld()).toBe(false)
  expect([...recorderPorts.keptTakes.keys()]).toEqual([riverText])
})

it('stops the voice when the player leaves', async () => {
  const browserVoice = fakeBrowserVoice({ canSpeak: true })
  const { leave } = openSentences({ browserVoice })
  await tapSay(riverText)
  await tapUnder(riverText, es.lessonsLessonWordListen())
  const wasSpeaking = browserVoice.isSpeaking()

  await leave()

  expect([wasSpeaking, browserVoice.isSpeaking()]).toEqual([true, false])
})

it('starts no take when the microphone is allowed after the player left', async () => {
  let allow = (): void => undefined
  const permission = new Promise<void>((settle) => {
    allow = settle
  })
  const recorderPorts = fakeRecorderPorts({ permission })
  const { leave } = openSentences({ recorderPorts })
  await tapSay(riverText)
  await tapUnder(riverText, es.lessonsLessonWordRecord())
  await leave()

  await act(async () => allow())

  expect([recorderPorts.asked(), recorderPorts.isMicrophoneHeld()]).toEqual([1, false])
  expect(recorderPorts.keptTakes.size).toBe(0)
})

const denialsAnnounced = (): ReadonlyArray<Element> =>
  [...document.querySelectorAll('[aria-live="polite"] [lang]')].filter(
    ({ textContent }) => textContent === es.lessonsLessonWordRecordDenied(),
  )

it('keeps Record blocked at the next sentence after a denial', async () => {
  openSentences({ recorderPorts: fakeRecorderPorts({ refusal: 'denied' }) })
  await tapSay(riverText)
  await tapUnder(riverText, es.lessonsLessonWordRecord())

  await tapSay(boatText)

  const record = buttonUnder(boatText, es.lessonsLessonWordRecord())
  expect(record.getAttribute('aria-disabled')).toBe('true')
})

it('announces a denied microphone once, not again at the next sentence', async () => {
  openSentences({ recorderPorts: fakeRecorderPorts({ refusal: 'denied' }) })
  await tapSay(riverText)
  await tapUnder(riverText, es.lessonsLessonWordRecord())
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
  openSentences()

  await tapSay(boatText)

  expect(shown).toEqual([boatText])
})

it('brings the open sentence into view again when its kept take arrives', async () => {
  const shown = sentencesBroughtIntoView()
  const recorderPorts = fakeRecorderPorts({ keptTakes: [[boatText, takeSaying('boat')]] })
  openSentences({ recorderPorts })

  await tapSay(boatText)

  expect(shown).toEqual([boatText, boatText])
})

const recordUnder = async (text: string): Promise<void> => {
  await tapUnder(text, es.lessonsLessonWordRecord())
  await tapUnder(text, es.lessonsLessonWordRecordStop())
}

it('brings the open sentence into view again when its first take ends', async () => {
  const shown = sentencesBroughtIntoView()
  openSentences()
  await tapSay(boatText)

  await recordUnder(boatText)

  expect(shown).toEqual([boatText, boatText])
})

it('brings the open sentence into view again when the microphone is denied', async () => {
  const shown = sentencesBroughtIntoView()
  openSentences({ recorderPorts: fakeRecorderPorts({ refusal: 'denied' }) })
  await tapSay(boatText)

  await tapUnder(boatText, es.lessonsLessonWordRecord())

  expect(shown).toEqual([boatText, boatText])
})

it.each([
  ['changes nothing', [river, boat]],
  ['lists the open sentence at another place', [boat, river]],
])('scrolls nothing when a later read %s', async (_, reread) => {
  const shown = sentencesBroughtIntoView()
  const recorderPorts = fakeRecorderPorts({ keptTakes: [[boatText, takeSaying('boat')]] })
  const { readAgainAs } = openSentences({ recorderPorts })
  await tapSay(boatText)
  const shownAtOpening = [...shown]

  await readAgainAs(reread)

  expect(controlsUnder(boatText)).toContain(es.lessonsLessonWordTakePlay())
  expect(shown).toEqual(shownAtOpening)
})

it('scrolls nothing when the take of a closed sentence is kept', async () => {
  const shown = sentencesBroughtIntoView()
  let close = (): void => undefined
  const closing = new Promise<void>((settle) => {
    close = settle
  })
  const recorderPorts = fakeRecorderPorts({ closing })
  openSentences({ recorderPorts })
  await tapSay(boatText)
  await recordUnder(boatText)
  await tapSay(boatText)

  await act(async () => close())

  expect([...recorderPorts.keptTakes.keys()]).toEqual([boatText])
  expect(shown).toEqual([boatText])
})

it.each<[string, (leave: () => Promise<void>) => Promise<void>]>([
  ['closes the sentence', () => tapSay(riverText)],
  ['opens a second sentence', () => tapSay(boatText)],
  ['leaves', (leave) => leave()],
])('plays nothing when the player %s while Play yours closes the take', async (_, goOn) => {
  let close = (): void => undefined
  const closing = new Promise<void>((settle) => {
    close = settle
  })
  const keptTakes = [[riverText, takeSaying('older')]] as const
  const recorderPorts = fakeRecorderPorts({ closing, keptTakes })
  const { leave } = openSentences({ recorderPorts })
  await tapSay(riverText)
  await tapUnder(riverText, es.lessonsLessonWordRecord())
  await tapUnder(riverText, es.lessonsLessonWordTakePlay())
  await goOn(leave)

  await act(async () => close())

  expect([recorderPorts.isMicrophoneHeld(), recorderPorts.playing()]).toEqual([false, undefined])
})

it('scrolls nothing when another tab deletes the takes', async () => {
  const shown = sentencesBroughtIntoView()
  const recorderPorts = fakeRecorderPorts({ keptTakes: [[boatText, takeSaying('boat')]] })
  openSentences({ recorderPorts })
  await tapSay(boatText)
  const shownAtOpening = [...shown]

  await act(async () => anotherOpenTab(recorderPorts).otherTabs.tellTakesDeleted())

  expect(controlsUnder(boatText)).toEqual(listenAndRecord)
  expect(shown).toEqual(shownAtOpening)
})

it('asks the api for nothing to listen, record or play', async () => {
  const fetch = vi.fn()
  vi.stubGlobal('fetch', fetch)
  const recorderPorts = fakeRecorderPorts()
  openSentences({ recorderPorts })

  await tapSay(riverText)
  await tapUnder(riverText, es.lessonsLessonWordListen())
  await tapUnder(riverText, es.lessonsLessonWordRecord())
  await tapUnder(riverText, es.lessonsLessonWordRecordStop())
  await tapUnder(riverText, es.lessonsLessonWordTakePlay())

  expect(recorderPorts.playing()).toBeDefined()
  expect(fetch).not.toHaveBeenCalled()
})
