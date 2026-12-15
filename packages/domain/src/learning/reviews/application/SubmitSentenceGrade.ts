import type { DomainError } from '#DomainError'
import type { MemoryTerms } from '#memory/domain/MemoryTerms'
import type { Clock } from '#platform/domain/Clock'
import type { UnitOfWork } from '#platform/domain/UnitOfWork'
import type { Result } from '#Result'
import { mutateLearner } from '../../application/mutateLearner'
import type { LessonCatalog } from '../../curriculum/domain/LessonCatalog'
import type { ReviewOutcome } from '../domain/ReviewOutcome'
import type { ReviewStores } from '../domain/ReviewStores'
import type { GradeSentenceCommand } from '../domain/SentenceGrade'
import { gradeSentence } from './gradeSentence'
import { readReviewOutcome } from './readReviewOutcome'

export type SubmitSentenceGradeDependencies = {
  readonly unitOfWork: UnitOfWork<ReviewStores>
  readonly clock: Clock
  readonly lessons: LessonCatalog
  readonly memoryTerms: MemoryTerms
}

export class SubmitSentenceGrade {
  constructor(private readonly dependencies: SubmitSentenceGradeDependencies) {}

  async execute(command: GradeSentenceCommand): Promise<Result<ReviewOutcome, DomainError>> {
    const { unitOfWork, clock, lessons, memoryTerms } = this.dependencies
    return mutateLearner(
      command.playerId,
      async (stores) => {
        const graded = await gradeSentence(command, {
          ...stores,
          lessons,
          clock,
          terms: memoryTerms,
        })
        return graded.ok ? readReviewOutcome(command, graded.value, stores, lessons) : graded
      },
      unitOfWork,
    )
  }
}
