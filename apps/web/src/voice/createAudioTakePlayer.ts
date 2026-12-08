import type { TakePlayer } from './TakePlayer'

interface PlayingTake {
  readonly audio: HTMLAudioElement
  readonly url: string
}

export function createAudioTakePlayer(): TakePlayer {
  let playing: PlayingTake | undefined
  const stop = (): void => {
    if (playing === undefined) {
      return
    }
    playing.audio.pause()
    URL.revokeObjectURL(playing.url)
    playing = undefined
  }
  return {
    play: (take) => {
      stop()
      const url = URL.createObjectURL(take)
      const audio = new Audio(url)
      playing = { audio, url }
      audio.play().catch(() => undefined)
    },
    stop,
  }
}
