import type { BrowserRecorder } from './BrowserRecorder'
import { createMicrophoneCloser } from './createMicrophoneCloser'
import { longestTakeMilliseconds } from './longestTakeMilliseconds'
import type { Microphone, OpenMicrophone } from './Microphone'
import type { TakePlayer } from './TakePlayer'
import type { TakeSlot, TakeStore } from './TakeStore'

export interface BrowserRecorderPorts {
  readonly microphone: Microphone
  readonly takes: TakeStore
  readonly player: TakePlayer
}

interface RunningTake {
  readonly slot: TakeSlot
  readonly microphone: OpenMicrophone
  readonly limit: ReturnType<typeof setTimeout>
  readonly onEnded: (take: Blob | undefined) => void
}

export function createBrowserRecorder({
  microphone,
  takes,
  player,
}: BrowserRecorderPorts): BrowserRecorder {
  const closer = createMicrophoneCloser()
  let running: RunningTake | undefined
  let lastAsk: symbol | undefined
  let deletions = 0
  let lastKeeping = Promise.resolve()
  const end = (): RunningTake | undefined => {
    const ended = running
    running = undefined
    lastAsk = undefined
    closer.dropNext()
    clearTimeout(ended?.limit)
    return ended
  }
  const keepTakeOf = async (ended: RunningTake): Promise<void> => {
    const deletionsBefore = deletions
    const take = await closer.close(ended.microphone)
    if (take.size === 0 || deletions !== deletionsBefore) {
      ended.onEnded(undefined)
      return
    }
    const answer = await ended.slot.keep(take)
    ended.onEnded(answer === 'deleted' ? undefined : take)
  }
  const stop = (): Promise<void> => {
    const ended = end()
    if (ended !== undefined) {
      lastKeeping = keepTakeOf(ended)
    }
    return lastKeeping
  }
  return {
    readTake: async (frame) => {
      await lastKeeping
      return takes.read(frame)
    },
    record: async (frame, onEnded) => {
      stop()
      const ask = Symbol(frame)
      lastAsk = ask
      const slot = await takes.openSlot(frame)
      if (lastAsk !== ask) {
        return 'dropped'
      }
      const answer = await microphone.open()
      if (answer.kind !== 'open') {
        return answer.kind
      }
      if (lastAsk !== ask) {
        await closer.close(answer.microphone)
        return 'dropped'
      }
      player.stop()
      const limit = setTimeout(stop, longestTakeMilliseconds)
      running = { slot, microphone: answer.microphone, limit, onEnded }
      return 'recording'
    },
    stop,
    stopThen: (next) => {
      stop()
      closer.onceClosed(next)
    },
    play: player.play,
    stopPlaying: player.stop,
    sounding: player.sounding,
    deleteTakes: () => {
      deletions += 1
      const dropped = end()
      if (dropped !== undefined) {
        closer.close(dropped.microphone).then(() => dropped.onEnded(undefined))
      }
      player.stop()
      return takes.deleteAll()
    },
  }
}
