import type { FrameSpan } from './FrameSpan'

export type KeepGoingSpan = FrameSpan & {
  readonly isReadWord: boolean
}

export type KeepGoingSpans = readonly [KeepGoingSpan, ...ReadonlyArray<KeepGoingSpan>]
