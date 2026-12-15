import type { Instant } from '#time/Instant'
import type { BandStart } from './BandStart'

export const hasBandStartedAt = (starts: ReadonlyArray<BandStart>, now: Instant): boolean =>
  starts.some(({ startedAt }) => startedAt.epochMilliseconds <= now.epochMilliseconds)
