import type { MicrophoneCloser } from './createMicrophoneCloser'
import type { TakeDeletions } from './createTakeDeletions'
import type { OpenMicrophone } from './Microphone'
import type { TakeSlot } from './TakeStore'

export interface RunningTake {
  readonly slot: TakeSlot
  readonly microphone: OpenMicrophone
  readonly limit: ReturnType<typeof setTimeout>
  readonly onEnded: (take: Blob | undefined) => void
}

export type TakeOutcome = Blob | 'empty' | 'deleted'

export interface TakeInProgress {
  readonly startRequest: () => () => boolean
  readonly begin: (take: RunningTake) => void
  readonly stop: () => Promise<TakeOutcome>
  readonly drop: () => void
  readonly lastKeeping: () => Promise<TakeOutcome>
}

async function storeTake(
  ended: RunningTake,
  closer: MicrophoneCloser,
  deletions: TakeDeletions,
): Promise<TakeOutcome> {
  const wereTakesDeleted = deletions.watch()
  const take = await closer.close(ended.microphone)
  if (wereTakesDeleted()) {
    return 'deleted'
  }
  if (take.size === 0) {
    return 'empty'
  }
  const answer = await ended.slot.keep(take)
  return answer === 'deleted' || wereTakesDeleted() ? 'deleted' : take
}

export function createTakeInProgress(
  closer: MicrophoneCloser,
  deletions: TakeDeletions,
): TakeInProgress {
  let running: RunningTake | undefined
  let lastRequest: symbol | undefined
  let lastKeeping: Promise<TakeOutcome> = Promise.resolve('empty')
  const end = (): RunningTake | undefined => {
    const ended = running
    running = undefined
    lastRequest = undefined
    closer.dropNext()
    clearTimeout(ended?.limit)
    return ended
  }
  const keep = async (ended: RunningTake): Promise<TakeOutcome> => {
    const outcome = await storeTake(ended, closer, deletions)
    ended.onEnded(outcome instanceof Blob ? outcome : undefined)
    return outcome
  }
  return {
    startRequest: () => {
      const request = Symbol('request')
      lastRequest = request
      return () => lastRequest === request
    },
    begin: (take) => {
      running = take
    },
    stop: () => {
      const ended = end()
      if (ended !== undefined) {
        lastKeeping = keep(ended)
      }
      return lastKeeping
    },
    drop: () => {
      const dropped = end()
      if (dropped !== undefined) {
        closer.close(dropped.microphone).then(() => dropped.onEnded(undefined))
      }
    },
    lastKeeping: () => lastKeeping,
  }
}
