import type { Instant } from '#time/Instant'
import type { Band } from './Band'

export type StartedBand = {
  readonly band: Band
  readonly startedAt: Instant
}
