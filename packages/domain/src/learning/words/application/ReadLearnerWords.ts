import type { DomainError } from '#DomainError'
import type { MemoryTerms } from '#memory/domain/MemoryTerms'
import type { Clock } from '#platform/domain/Clock'
import type { PlayerId } from '#player/PlayerId'
import type { Result } from '#Result'
import type { LearnerWords } from '../domain/LearnerWords'
import type { LearnerWordsReader } from '../domain/LearnerWordsReader'
import { type LearnerWordsLibrary, learnerWordsOf } from '../domain/learnerWordsOf'

export type ReadLearnerWordsDependencies = {
  readonly learnerWords: LearnerWordsReader
  readonly lessons: LearnerWordsLibrary
  readonly memoryTerms: MemoryTerms
  readonly clock: Clock
}

export class ReadLearnerWords {
  constructor(private readonly dependencies: ReadLearnerWordsDependencies) {}

  async execute(playerId: PlayerId): Promise<Result<LearnerWords, DomainError>> {
    const { learnerWords, lessons, memoryTerms, clock } = this.dependencies
    const readAt = clock.now()
    const stored = await learnerWords.storedWordsOf(
      playerId,
      lessons.wordsToWorkOnTerms().lastReviews,
    )
    return stored.ok ? learnerWordsOf(stored.value, lessons, readAt, memoryTerms) : stored
  }
}
