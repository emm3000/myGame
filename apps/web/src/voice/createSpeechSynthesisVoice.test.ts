import { afterEach, expect, it, vi } from 'vitest'
import { createSpeechSynthesisVoice } from './createSpeechSynthesisVoice'

interface ListedVoice {
  readonly name: string
  readonly lang: string
  readonly localService: boolean
  readonly default: boolean
}

interface Spoken {
  readonly text: string
  readonly voice: string | undefined
  readonly lang: string
}

class StubUtterance extends EventTarget {
  voice: ListedVoice | null = null
  lang = ''
  rate = 1
  constructor(readonly text: string) {
    super()
  }
}

class StubSpeechSynthesis extends EventTarget {
  queue: ReadonlyArray<Spoken> = []
  rates: ReadonlyArray<number> = []

  constructor(private voices: ReadonlyArray<ListedVoice>) {
    super()
  }

  getVoices(): ReadonlyArray<ListedVoice> {
    return this.voices
  }

  list(voices: ReadonlyArray<ListedVoice>): void {
    this.voices = voices
    this.dispatchEvent(new Event('voiceschanged'))
  }

  speak({ text, voice, lang, rate }: StubUtterance): void {
    this.queue = [...this.queue, { text, voice: voice?.name, lang }]
    this.rates = [...this.rates, rate]
  }

  cancel(): void {
    this.queue = []
  }
}

const voiceOf = (name: string, overrides: Partial<ListedVoice> = {}): ListedVoice => ({
  name,
  lang: 'en-US',
  localService: true,
  default: false,
  ...overrides,
})

const localUsVoice = voiceOf('Local US')
const remoteUsVoice = voiceOf('Remote US', { localService: false })
const localUkVoice = voiceOf('Local UK', { lang: 'en-GB' })
const localSpanishVoice = voiceOf('Local Spanish', { lang: 'es-ES', default: true })

const browserListing = (...voices: ReadonlyArray<ListedVoice>): StubSpeechSynthesis => {
  const synthesis = new StubSpeechSynthesis(voices)
  vi.stubGlobal('speechSynthesis', synthesis)
  vi.stubGlobal('SpeechSynthesisUtterance', StubUtterance)
  return synthesis
}

const homeLines = ['home', 'This is my home.']

afterEach(() => {
  vi.unstubAllGlobals()
})

it('says each line in turn in the local US English voice', () => {
  const synthesis = browserListing(localSpanishVoice, remoteUsVoice, localUkVoice, localUsVoice)

  createSpeechSynthesisVoice().say(homeLines)

  expect(synthesis.queue).toEqual([
    { text: 'home', voice: 'Local US', lang: 'en-US' },
    { text: 'This is my home.', voice: 'Local US', lang: 'en-US' },
  ])
})

it("says each line at four fifths of the voice's normal speed", () => {
  const synthesis = browserListing(localUsVoice)

  createSpeechSynthesisVoice().say(homeLines)

  expect(synthesis.rates).toEqual([0.8, 0.8])
})

it.each([
  ['another English', localUkVoice],
  ['another language', localSpanishVoice],
  ['a remote US English voice', remoteUsVoice],
])('cannot speak when the browser lists only %s', (_, voice) => {
  browserListing(voice)

  expect(createSpeechSynthesisVoice().canSpeak()).toBe(false)
})

it('says nothing when it cannot speak', () => {
  const synthesis = browserListing(localSpanishVoice, remoteUsVoice, localUkVoice)

  createSpeechSynthesisVoice().say(homeLines)

  expect(synthesis.queue).toEqual([])
})

it('cannot speak in a browser without speech', () => {
  vi.stubGlobal('speechSynthesis', undefined)

  expect(createSpeechSynthesisVoice().canSpeak()).toBe(false)
})

it('cannot speak before the voice list arrives', () => {
  browserListing()

  expect(createSpeechSynthesisVoice().canSpeak()).toBe(false)
})

it('tells a listener that the voice list arrived', () => {
  const synthesis = browserListing()
  const voice = createSpeechSynthesisVoice()
  const heard: boolean[] = []
  voice.onVoicesChanged(() => heard.push(voice.canSpeak()))

  synthesis.list([localUsVoice])

  expect(heard).toEqual([true])
})

it('tells a listener nothing once it left', () => {
  const synthesis = browserListing()
  const heard: string[] = []
  const leave = createSpeechSynthesisVoice().onVoicesChanged(() => heard.push('list'))

  leave()
  synthesis.list([localUsVoice])

  expect(heard).toEqual([])
})

it('starts over when asked again before it finished', () => {
  const synthesis = browserListing(localUsVoice)
  const voice = createSpeechSynthesisVoice()

  voice.say(homeLines)
  voice.say(['town'])

  expect(synthesis.queue.map(({ text }) => text)).toEqual(['town'])
})

it('drops the line it is saying and the ones after it when stopped', () => {
  const synthesis = browserListing(localUsVoice)
  const voice = createSpeechSynthesisVoice()
  voice.say(homeLines)

  voice.stop()

  expect(synthesis.queue).toEqual([])
})

it('has nothing to stop in a browser without speech', () => {
  vi.stubGlobal('speechSynthesis', undefined)

  expect(() => createSpeechSynthesisVoice().stop()).not.toThrow()
})

it("speaks in Samantha before macOS's novelty voices, which the list names first", () => {
  const synthesis = browserListing(voiceOf('Albert'), voiceOf('Samantha'))

  createSpeechSynthesisVoice().say(['home'])

  expect(synthesis.queue.map(({ voice }) => voice)).toEqual(['Samantha'])
})

it("speaks in the browser's default voice when it is a local US English one", () => {
  const picked = voiceOf('Picked', { default: true })
  const synthesis = browserListing(voiceOf('Albert'), voiceOf('Samantha'), picked)

  createSpeechSynthesisVoice().say(['home'])

  expect(synthesis.queue.map(({ voice }) => voice)).toEqual(['Picked'])
})
