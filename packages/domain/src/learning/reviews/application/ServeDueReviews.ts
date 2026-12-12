import type { DomainError } from '#DomainError'
import type { Clock } from '#platform/domain/Clock'
import type { UnitOfWork } from '#platform/domain/UnitOfWork'
import type { PlayerId } from '#player/PlayerId'
import type { Result } from '#Result'
import { mutateLearner } from '../../application/mutateLearner'
import type { DueReviews } from '../domain/DueReviews'
import type { ReviewStores } from '../domain/ReviewStores'
import { type ReviewTerms, readDueReviews } from './readDueReviews'

export type ServeDueReviewsQuery = {
  readonly playerId: PlayerId
}

export type ServeDueReviewsDependencies = ReviewTerms & {
  readonly unitOfWork: UnitOfWork<ReviewStores>
  readonly clock: Clock
}

export class ServeDueReviews {
  constructor(private readonly dependencies: ServeDueReviewsDependencies) {}

  async execute({ playerId }: ServeDueReviewsQuery): Promise<Result<DueReviews, DomainError>> {
    const { unitOfWork, clock } = this.dependencies
    return mutateLearner(
      playerId,
      (stores) => {
        const servedAt = clock.now()
        return readDueReviews(playerId, stores, { now: () => servedAt }, this.dependencies)
      },
      unitOfWork,
    )
  }
}
