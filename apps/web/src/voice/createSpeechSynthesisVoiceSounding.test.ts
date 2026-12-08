import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import type { BrowserVoice } from './BrowserVoice'
import { createSpeechSynthesisVoice } from './createSpeechSynthesisVoice'

class StubUtterance extends EventTarget {
  constructor(readonly text: string) {
    super()
  }
}

class StubSpeechSynthesis extends EventTarget {
  queue: ReadonlyArray<StubUtterance> = []
  speaking = false
  pending = false

  getVoices(): ReadonlyArray<object> {
    return [{ name: 'Local US', lang: 'en-US', localService: true, default: true }]
  }

  speak(utterance: StubUtterance): void {
    this.queue = [...this.queue, utterance]
    this.pending = true
  }

  cancel(): void {
    this.queue = []
    this.speaking = false
    this.pending = false
  }
}

interface AskedVoice {
  readonly voice: BrowserVoice
  readonly synthesis: StubSpeechSynthesis
  readonly word: StubUtterance
  readonly frame: StubUtterance
}

const homeLines = ['home', 'This is my home.']

const voiceAskedToSayHome = (): AskedVoice => {
  const synthesis = new StubSpeechSynthesis()
  vi.stubGlobal('speechSynthesis', synthesis)
  vi.stubGlobal('SpeechSynthesisUtterance', StubUtterance)
  const voice = createSpeechSynthesisVoice()
  voice.say(homeLines)
  const [word = new StubUtterance(''), frame = new StubUtterance('')] = synthesis.queue
  return { voice, synthesis, word, frame }
}

const hear = (utterance: StubUtterance, event: 'start' | 'end' | 'error'): void => {
  utterance.dispatchEvent(new Event(event))
}

beforeEach(() => {
  vi.useFakeTimers()
})

afterEach(() => {
  vi.useRealTimers()
  vi.unstubAllGlobals()
})

it('is not sounding before a line starts', () => {
  const { voice } = voiceAskedToSayHome()

  expect(voice.sounding.isSounding()).toBe(false)
})

it.each(['word', 'frame'] as const)('is sounding once the %s starts', (line) => {
  const asked = voiceAskedToSayHome()

  hear(asked[line], 'start')

  expect(asked.voice.sounding.isSounding()).toBe(true)
})

it('is still sounding when a line before the last ends', () => {
  const { voice, word } = voiceAskedToSayHome()
  hear(word, 'start')

  hear(word, 'end')

  expect(voice.sounding.isSounding()).toBe(true)
})

it('goes quiet when the last line ends', () => {
  const { voice, frame } = voiceAskedToSayHome()
  hear(frame, 'start')

  hear(frame, 'end')

  expect(voice.sounding.isSounding()).toBe(false)
})

it.each(['word', 'frame'] as const)('goes quiet at an error of the %s', (line) => {
  const asked = voiceAskedToSayHome()
  hear(asked[line], 'start')

  hear(asked[line], 'error')

  expect(asked.voice.sounding.isSounding()).toBe(false)
})

it('is sounding again when a line starts after an error of the one before it', () => {
  const { voice, word, frame } = voiceAskedToSayHome()
  hear(word, 'error')

  hear(frame, 'start')

  expect(voice.sounding.isSounding()).toBe(true)
})

it('goes quiet at once when stopped', () => {
  const { voice, word } = voiceAskedToSayHome()
  hear(word, 'start')

  voice.stop()

  expect(voice.sounding.isSounding()).toBe(false)
})

it('goes quiet when asked again, until the new lines start', () => {
  const { voice, word } = voiceAskedToSayHome()
  hear(word, 'start')

  voice.say(['town'])

  expect(voice.sounding.isSounding()).toBe(false)
})

it('stays quiet when a line of an earlier request starts', () => {
  const { voice, word } = voiceAskedToSayHome()
  voice.say(['town'])

  hear(word, 'start')

  expect(voice.sounding.isSounding()).toBe(false)
})

it.each(['end', 'error'] as const)('is still sounding at the %s of an earlier request', (event) => {
  const { voice, synthesis, frame } = voiceAskedToSayHome()
  voice.say(['town'])
  for (const utterance of synthesis.queue) {
    hear(utterance, 'start')
  }

  hear(frame, event)

  expect(voice.sounding.isSounding()).toBe(true)
})

it('stays quiet when a line starts after the stop', () => {
  const { voice, word } = voiceAskedToSayHome()
  voice.stop()

  hear(word, 'start')

  expect(voice.sounding.isSounding()).toBe(false)
})

it('goes quiet within 500 ms of a lost end, once nothing is speaking or pending', async () => {
  const { voice, synthesis, frame } = voiceAskedToSayHome()
  hear(frame, 'start')
  synthesis.speaking = false
  synthesis.pending = false

  await vi.advanceTimersByTimeAsync(500)

  expect(voice.sounding.isSounding()).toBe(false)
})

it.each(['speaking', 'pending'] as const)('is still sounding while a line is %s', async (state) => {
  const { voice, synthesis, frame } = voiceAskedToSayHome()
  hear(frame, 'start')
  synthesis.pending = false
  synthesis[state] = true

  await vi.advanceTimersByTimeAsync(14_999)

  expect(voice.sounding.isSounding()).toBe(true)
})

it('goes quiet 15 seconds after the last line started, though the browser says it speaks', async () => {
  const { voice, synthesis, frame } = voiceAskedToSayHome()
  hear(frame, 'start')
  synthesis.speaking = true

  await vi.advanceTimersByTimeAsync(15_000)

  expect(voice.sounding.isSounding()).toBe(false)
})

it('cancels the speech 15 seconds after the last line started', async () => {
  const { synthesis, frame } = voiceAskedToSayHome()
  hear(frame, 'start')
  synthesis.speaking = true

  await vi.advanceTimersByTimeAsync(15_000)

  expect(synthesis.queue).toEqual([])
})

it('counts the 15 seconds from the last line, not from the one before it', async () => {
  const { voice, synthesis, word, frame } = voiceAskedToSayHome()
  hear(word, 'start')
  synthesis.speaking = true
  await vi.advanceTimersByTimeAsync(10_000)
  hear(frame, 'start')

  await vi.advanceTimersByTimeAsync(14_999)

  expect(voice.sounding.isSounding()).toBe(true)
})
