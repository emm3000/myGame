import type { Sounding } from './Sounding'

export type RecordAnswer = 'recording' | 'denied' | 'unreachable' | 'dropped'

export interface BrowserRecorder {
  readonly readTake: (frame: string) => Promise<Blob | undefined>
  readonly record: (
    frame: string,
    onEnded: (take: Blob | undefined) => void,
  ) => Promise<RecordAnswer>
  readonly stop: () => void
  readonly stopThen: (next: () => void) => void
  readonly stopThenPlay: (olderTake: Blob) => Promise<void>
  readonly play: (take: Blob) => void
  readonly stopPlaying: () => void
  readonly sounding: Sounding
  readonly onTakesDeleted: (listener: () => void) => () => void
  readonly deleteTakes: () => Promise<void>
}
