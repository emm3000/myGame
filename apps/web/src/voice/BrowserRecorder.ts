export type RecordAnswer = 'recording' | 'denied' | 'unreachable' | 'dropped'

export interface BrowserRecorder {
  readonly readTake: (frame: string) => Promise<Blob | undefined>
  readonly record: (
    frame: string,
    onEnded: (take: Blob | undefined) => void,
  ) => Promise<RecordAnswer>
  readonly stop: () => void
  readonly play: (take: Blob) => void
  readonly stopPlaying: () => void
  readonly deleteTakes: () => Promise<void>
}
