import { Instant } from '#time/Instant'

export const CALL_WINDOW_MILLISECONDS = 24 * 3_600_000

export const callWindowStartAt = (now: Instant): Instant =>
  Instant.fromEpochMilliseconds(now.epochMilliseconds - CALL_WINDOW_MILLISECONDS)
