import type { Sounding } from './Sounding'

export interface TakePlayer {
  readonly play: (take: Blob) => void
  readonly stop: () => void
  readonly sounding: Sounding
}
