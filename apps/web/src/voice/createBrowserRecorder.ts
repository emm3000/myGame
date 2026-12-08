import type { BrowserRecorder } from './BrowserRecorder'
import type { Microphone, OpenMicrophone } from './Microphone'
import type { TakePlayer } from './TakePlayer'
import type { TakeStore } from './TakeStore'

export interface BrowserRecorderPorts {
  readonly microphone: Microphone
  readonly takes: TakeStore
  readonly player: TakePlayer
}

const longestTakeMilliseconds = 15_000

interface RunningTake {
  readonly frame: string
  readonly microphone: OpenMicrophone
  readonly limit: ReturnType<typeof setTimeout>
  readonly onEnded: (take: Blob | undefined) => void
}

export function createBrowserRecorder({
  microphone,
  takes,
  player,
}: BrowserRecorderPorts): BrowserRecorder {
  let running: RunningTake | undefined
  let lastAsk: symbol | undefined
  let deletions = 0
  const end = (): RunningTake | undefined => {
    const ended = running
    running = undefined
    lastAsk = undefined
    clearTimeout(ended?.limit)
    return ended
  }
  const stop = async (): Promise<void> => {
    const ended = end()
    if (ended === undefined) {
      return
    }
    const deletionsBefore = deletions
    const take = await ended.microphone.finish()
    if (take.size === 0 || deletions !== deletionsBefore) {
      ended.onEnded(undefined)
      return
    }
    await takes.keep(ended.frame, take)
    ended.onEnded(take)
  }
  return {
    readTake: takes.read,
    record: async (frame, onEnded) => {
      stop()
      const ask = Symbol(frame)
      lastAsk = ask
      const answer = await microphone.open()
      if (answer.kind !== 'open') {
        return answer.kind
      }
      if (lastAsk !== ask) {
        await answer.microphone.finish()
        return 'dropped'
      }
      player.stop()
      const limit = setTimeout(stop, longestTakeMilliseconds)
      running = { frame, microphone: answer.microphone, limit, onEnded }
      return 'recording'
    },
    stop,
    play: player.play,
    stopPlaying: player.stop,
    sounding: player.sounding,
    deleteTakes: () => {
      deletions += 1
      const dropped = end()
      dropped?.microphone.finish().then(() => dropped.onEnded(undefined))
      player.stop()
      return takes.deleteAll()
    },
  }
}
