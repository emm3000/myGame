import type { LessonLibrary } from '#content/domain/LessonLibrary'
import type { DomainError } from '#DomainError'
import type { MemoryTerms } from '#memory/domain/MemoryTerms'
import type { Clock } from '#platform/domain/Clock'
import type { UnitOfWork } from '#platform/domain/UnitOfWork'
import type { PlayerId } from '#player/PlayerId'
import type { Result } from '#Result'
import { mutateLearner } from '../../application/mutateLearner'
import type { WordId } from '../../domain/Lesson'
import type { ReviewStores } from '../domain/ReviewStores'
import { type Hint, requestHint } from './requestHint'

export type RequestReviewHintCommand = {
  readonly playerId: PlayerId
  readonly wordId: WordId
}

export type RequestReviewHintDependencies = {
  readonly unitOfWork: UnitOfWork<ReviewStores>
  readonly clock: Clock
  readonly lessons: LessonLibrary
  readonly memoryTerms: MemoryTerms
}

export class RequestReviewHint {
  constructor(private readonly dependencies: RequestReviewHintDependencies) {}

  async execute({
    playerId,
    wordId,
  }: RequestReviewHintCommand): Promise<Result<Hint, DomainError>> {
    const { unitOfWork, clock, lessons, memoryTerms } = this.dependencies
    return mutateLearner(
      playerId,
      ({ cards, pendingReviews }) =>
        requestHint(
          { playerId, wordId },
          { cards, pendingReviews, lessons, clock, terms: memoryTerms },
        ),
      unitOfWork,
    )
  }
}
