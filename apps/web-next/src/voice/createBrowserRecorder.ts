import type { BrowserRecorder } from './BrowserRecorder'
import { createMicrophoneCloser } from './createMicrophoneCloser'
import { longestTakeMilliseconds } from './longestTakeMilliseconds'
import type { Microphone, OpenMicrophone } from './Microphone'
import type { OtherTabs } from './OtherTabs'
import type { TakePlayer } from './TakePlayer'
import type { TakeSlot, TakeStore } from './TakeStore'

export interface BrowserRecorderPorts {
  readonly microphone: Microphone
  readonly takes: TakeStore
  readonly player: TakePlayer
  readonly otherTabs: OtherTabs
}

interface RunningTake {
  readonly slot: TakeSlot
  readonly microphone: OpenMicrophone
  readonly limit: ReturnType<typeof setTimeout>
  readonly onEnded: (take: Blob | undefined) => void
}

type TakeOutcome = Blob | 'empty' | 'deleted'

export function createBrowserRecorder({
  microphone,
  takes,
  player,
  otherTabs,
}: BrowserRecorderPorts): BrowserRecorder {
  const closer = createMicrophoneCloser()
  const deletionListeners = new Set<() => void>()
  let running: RunningTake | undefined
  let lastAsk: symbol | undefined
  let deletions = 0
  let lastKeeping: Promise<TakeOutcome> = Promise.resolve('empty')
  const end = (): RunningTake | undefined => {
    const ended = running
    running = undefined
    lastAsk = undefined
    closer.dropNext()
    clearTimeout(ended?.limit)
    return ended
  }
  const storeTakeOf = async (ended: RunningTake): Promise<TakeOutcome> => {
    const deletionsBefore = deletions
    const take = await closer.close(ended.microphone)
    if (deletions !== deletionsBefore) {
      return 'deleted'
    }
    if (take.size === 0) {
      return 'empty'
    }
    const answer = await ended.slot.keep(take)
    return answer === 'deleted' || deletions !== deletionsBefore ? 'deleted' : take
  }
  const keepTakeOf = async (ended: RunningTake): Promise<TakeOutcome> => {
    const outcome = await storeTakeOf(ended)
    ended.onEnded(outcome instanceof Blob ? outcome : undefined)
    return outcome
  }
  const stop = (): Promise<TakeOutcome> => {
    const ended = end()
    if (ended !== undefined) {
      lastKeeping = keepTakeOf(ended)
    }
    return lastKeeping
  }
  const dropTakes = (): void => {
    deletions += 1
    const dropped = end()
    if (dropped !== undefined) {
      closer.close(dropped.microphone).then(() => dropped.onEnded(undefined))
    }
    player.stop()
    for (const listener of deletionListeners) {
      listener()
    }
  }
  otherTabs.onTakesDeleted(dropTakes)
  return {
    readTake: async (frame) => {
      const deletionsBefore = deletions
      await lastKeeping
      const kept = await takes.read(frame)
      return deletions === deletionsBefore ? kept : undefined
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
    stopThenPlay: async (olderTake) => {
      const keeping = stop()
      const ask = Symbol('play')
      lastAsk = ask
      const outcome = await keeping
      if (lastAsk !== ask || outcome === 'deleted') {
        return
      }
      player.play(outcome === 'empty' ? olderTake : outcome)
    },
    play: player.play,
    stopPlaying: player.stop,
    sounding: player.sounding,
    onTakesDeleted: (listener) => {
      deletionListeners.add(listener)
      return () => deletionListeners.delete(listener)
    },
    deleteTakes: async () => {
      dropTakes()
      await takes.deleteAll()
      otherTabs.tellTakesDeleted()
    },
  }
}
