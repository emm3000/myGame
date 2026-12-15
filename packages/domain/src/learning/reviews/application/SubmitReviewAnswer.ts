import type { DomainError } from '#DomainError'
import type { MemoryTerms } from '#memory/domain/MemoryTerms'
import type { Clock } from '#platform/domain/Clock'
import type { UnitOfWork } from '#platform/domain/UnitOfWork'
import type { PlayerId } from '#player/PlayerId'
import type { Result } from '#Result'
import { mutateLearner } from '../../application/mutateLearner'
import type { LessonCatalog } from '../../curriculum/domain/LessonCatalog'
import type { WordId } from '../../domain/Lesson'
import type { ReviewOutcome } from '../domain/ReviewOutcome'
import type { ReviewStores } from '../domain/ReviewStores'
import { answerReview } from './answerReview'
import { readReviewOutcome } from './readReviewOutcome'

export type SubmitReviewAnswerCommand = {
  readonly playerId: PlayerId
  readonly wordId: WordId
  readonly answer: string
}

export type SubmitReviewAnswerDependencies = {
  readonly unitOfWork: UnitOfWork<ReviewStores>
  readonly clock: Clock
  readonly lessons: LessonCatalog
  readonly memoryTerms: MemoryTerms
}

export class SubmitReviewAnswer {
  constructor(private readonly dependencies: SubmitReviewAnswerDependencies) {}

  async execute(command: SubmitReviewAnswerCommand): Promise<Result<ReviewOutcome, DomainError>> {
    const { unitOfWork, clock, lessons, memoryTerms } = this.dependencies
    return mutateLearner(
      command.playerId,
      async (stores) => {
        const answered = await answerReview(command, {
          ...stores,
          lessons,
          clock,
          terms: memoryTerms,
        })
        return answered.ok ? readReviewOutcome(command, answered.value, stores, lessons) : answered
      },
      unitOfWork,
    )
  }
}
