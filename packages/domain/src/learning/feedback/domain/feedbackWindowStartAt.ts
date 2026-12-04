import { Instant } from '#time/Instant'

export const FEEDBACK_WINDOW_MILLISECONDS = 24 * 3_600_000

export const feedbackWindowStartAt = (now: Instant): Instant =>
  Instant.fromEpochMilliseconds(now.epochMilliseconds - FEEDBACK_WINDOW_MILLISECONDS)
