import type { BrowserRecorder } from './BrowserRecorder'
import type { MicrophoneCloser } from './createMicrophoneCloser'
import type { TakeInProgress } from './createTakeInProgress'
import { longestTakeMilliseconds } from './longestTakeMilliseconds'
import type { Microphone } from './Microphone'
import type { TakePlayer } from './TakePlayer'
import type { TakeStore } from './TakeStore'

export interface StartRecordingParts {
  readonly microphone: Microphone
  readonly takes: TakeStore
  readonly player: TakePlayer
  readonly closer: MicrophoneCloser
  readonly inProgress: TakeInProgress
}

export function createStartRecording({
  microphone,
  takes,
  player,
  closer,
  inProgress,
}: StartRecordingParts): BrowserRecorder['record'] {
  return async (frame, onEnded) => {
    inProgress.stop()
    const isLastRequest = inProgress.startRequest()
    const slot = await takes.openSlot(frame)
    if (!isLastRequest()) {
      return 'dropped'
    }
    const answer = await microphone.open()
    if (answer.kind !== 'open') {
      return answer.kind
    }
    if (!isLastRequest()) {
      await closer.close(answer.microphone)
      return 'dropped'
    }
    player.stop()
    const limit = setTimeout(inProgress.stop, longestTakeMilliseconds)
    inProgress.begin({ slot, microphone: answer.microphone, limit, onEnded })
    return 'recording'
  }
}
