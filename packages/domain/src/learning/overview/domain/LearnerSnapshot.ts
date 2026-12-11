import type { Instant } from '#time/Instant'
import type { StoredLearner } from './LearnerReader'

export type LearnerSnapshot = StoredLearner & {
  readonly at: Instant
}
