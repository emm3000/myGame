import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { createAudioTakePlayer } from './createAudioTakePlayer'
import { takeSaying } from './fakeRecorderPorts.testSupport'
import type { TakePlayer } from './TakePlayer'

class StubAudio extends EventTarget {
  static made: ReadonlyArray<StubAudio> = []
  refuse: () => void = () => undefined

  constructor() {
    super()
    StubAudio.made = [...StubAudio.made, this]
  }

  play(): Promise<void> {
    return new Promise((_, reject) => {
      this.refuse = () => reject(new DOMException('refused', 'NotAllowedError'))
    })
  }

  pause(): void {}
}

interface PlayingHome {
  readonly player: TakePlayer
  readonly audio: StubAudio
}

const lastAudio = (): StubAudio => StubAudio.made.at(-1) ?? new StubAudio()

const playerAskedToPlay = (): PlayingHome => {
  const player = createAudioTakePlayer()
  player.play(takeSaying('home'))
  return { player, audio: lastAudio() }
}

const playerSounding = (): PlayingHome => {
  const asked = playerAskedToPlay()
  asked.audio.dispatchEvent(new Event('playing'))
  return asked
}

beforeEach(() => {
  StubAudio.made = []
  vi.stubGlobal('Audio', StubAudio)
})

afterEach(() => {
  vi.unstubAllGlobals()
})

it('is not sounding before the take starts to play', () => {
  expect(playerAskedToPlay().player.sounding.isSounding()).toBe(false)
})

it('is sounding once the take plays', () => {
  expect(playerSounding().player.sounding.isSounding()).toBe(true)
})

it.each([
  ['the take ended', 'ended'],
  ['the take cannot be played', 'error'],
  ['something outside the page paused it', 'pause'],
])('goes quiet when %s', (_, event) => {
  const { player, audio } = playerSounding()

  audio.dispatchEvent(new Event(event))

  expect(player.sounding.isSounding()).toBe(false)
})

it('goes quiet when the browser refuses to play', async () => {
  const { player, audio } = playerSounding()

  audio.refuse()
  await Promise.resolve()

  expect(player.sounding.isSounding()).toBe(false)
})

it('goes quiet at once when stopped', () => {
  const { player } = playerSounding()

  player.stop()

  expect(player.sounding.isSounding()).toBe(false)
})

it('is still sounding when the take it replaced reports its pause', () => {
  const { player, audio: replaced } = playerSounding()
  player.play(takeSaying('town'))
  lastAudio().dispatchEvent(new Event('playing'))

  replaced.dispatchEvent(new Event('pause'))

  expect(player.sounding.isSounding()).toBe(true)
})

it('is still sounding when the browser refuses the take it replaced', async () => {
  const { player, audio: replaced } = playerSounding()
  player.play(takeSaying('town'))
  lastAudio().dispatchEvent(new Event('playing'))

  replaced.refuse()
  await Promise.resolve()

  expect(player.sounding.isSounding()).toBe(true)
})
