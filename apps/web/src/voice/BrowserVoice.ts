import type { Sounding } from './Sounding'

export interface BrowserVoice {
  readonly canSpeak: () => boolean
  readonly onVoicesChanged: (listener: () => void) => () => void
  readonly say: (lines: ReadonlyArray<string>) => void
  readonly stop: () => void
  readonly sounding: Sounding
}
