import { createSoundingSwitch } from './createSoundingSwitch'
import type { TakePlayer } from './TakePlayer'

interface PlayingTake {
  readonly audio: HTMLAudioElement
  readonly url: string
}

const silencingEvents = ['ended', 'error', 'pause'] as const

export function createAudioTakePlayer(): TakePlayer {
  const { sounding, turn } = createSoundingSwitch()
  let playing: PlayingTake | undefined
  const stop = (): void => {
    if (playing === undefined) {
      return
    }
    playing.audio.pause()
    URL.revokeObjectURL(playing.url)
    playing = undefined
    turn(false)
  }
  return {
    play: (take) => {
      stop()
      const url = URL.createObjectURL(take)
      const audio = new Audio(url)
      playing = { audio, url }
      const turnWhilePlaying = (isSounding: boolean): void => {
        if (playing?.audio === audio) {
          turn(isSounding)
        }
      }
      audio.addEventListener('playing', () => turnWhilePlaying(true))
      for (const event of silencingEvents) {
        audio.addEventListener(event, () => turnWhilePlaying(false))
      }
      audio.play().catch(() => turnWhilePlaying(false))
    },
    stop,
    sounding,
  }
}
