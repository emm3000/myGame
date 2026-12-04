import type { DomainError } from '#DomainError'
import type { PlayerId } from '#player/PlayerId'
import { err, ok, type Result } from '#Result'
import { Instant } from '#time/Instant'
import type { FeedbackBudget } from './FeedbackBudget'
import type { CountedRequest } from './FeedbackRequest'
import { FEEDBACK_WINDOW_MILLISECONDS } from './feedbackWindowStartAt'

const nextAtOf = (
  requests: ReadonlyArray<CountedRequest>,
  allowed: number,
): Instant | undefined => {
  if (requests.length < allowed) {
    return undefined
  }
  const oldest = Math.min(...requests.map(({ askedAt }) => askedAt.epochMilliseconds))
  return Instant.fromEpochMilliseconds(oldest + FEEDBACK_WINDOW_MILLISECONDS)
}

export const refuseSpentFeedbackBudget = (
  requests: ReadonlyArray<CountedRequest>,
  playerId: PlayerId,
  budget: FeedbackBudget,
): Result<void, DomainError> => {
  const opensAt = [
    nextAtOf(
      requests.filter((request) => request.playerId === playerId),
      budget.requestsPerPlayer,
    ),
    nextAtOf(requests, budget.requestsPerGame),
  ].flatMap((instant) => (instant === undefined ? [] : [instant.epochMilliseconds]))
  return opensAt.length === 0
    ? ok(undefined)
    : err({
        kind: 'FeedbackBudgetSpent',
        nextAt: Instant.fromEpochMilliseconds(Math.max(...opensAt)),
      })
}
