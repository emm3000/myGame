import type { BrowserRecorder } from './BrowserRecorder'
import { createMicrophoneCloser } from './createMicrophoneCloser'
import { createStartRecording } from './createStartRecording'
import { createTakeDeletions } from './createTakeDeletions'
import { createTakeInProgress } from './createTakeInProgress'
import type { Microphone } from './Microphone'
import type { OtherTabs } from './OtherTabs'
import type { TakePlayer } from './TakePlayer'
import type { TakeStore } from './TakeStore'

export interface BrowserRecorderPorts {
  readonly microphone: Microphone
  readonly takes: TakeStore
  readonly player: TakePlayer
  readonly otherTabs: OtherTabs
}

export function createBrowserRecorder({
  microphone,
  takes,
  player,
  otherTabs,
}: BrowserRecorderPorts): BrowserRecorder {
  const closer = createMicrophoneCloser()
  const deletions = createTakeDeletions()
  const inProgress = createTakeInProgress(closer, deletions)
  const dropTakes = (): void => {
    deletions.countDeletion()
    inProgress.drop()
    player.stop()
    deletions.tellListeners()
  }
  otherTabs.onTakesDeleted(dropTakes)
  return {
    readTake: async (frame) => {
      const wereTakesDeleted = deletions.watch()
      await inProgress.lastKeeping()
      const kept = await takes.read(frame)
      return wereTakesDeleted() ? undefined : kept
    },
    record: createStartRecording({ microphone, takes, player, closer, inProgress }),
    stop: inProgress.stop,
    stopThen: (next) => {
      inProgress.stop()
      closer.onceClosed(next)
    },
    stopThenPlay: async (olderTake) => {
      const keeping = inProgress.stop()
      const isLastRequest = inProgress.startRequest()
      const outcome = await keeping
      if (!isLastRequest() || outcome === 'deleted') {
        return
      }
      player.play(outcome === 'empty' ? olderTake : outcome)
    },
    play: player.play,
    stopPlaying: player.stop,
    sounding: player.sounding,
    onTakesDeleted: deletions.onDeleted,
    deleteTakes: async () => {
      dropTakes()
      await takes.deleteAll()
      otherTabs.tellTakesDeleted()
    },
  }
}
