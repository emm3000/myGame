import type { Instant } from './Instant'

export const earlierOf = (left: Instant, right: Instant): Instant =>
  left.epochMilliseconds <= right.epochMilliseconds ? left : right
