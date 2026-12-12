import type { BandStartRepository } from '#holdout/domain/BandStartRepository'
import type { LearnerStores } from '../../domain/LearnerStores'
import type { RetainedLessonRepository } from '../../retention/domain/RetainedLessonRepository'
import type { PendingReviewRepository } from './PendingReviewRepository'
import type { ReviewLog } from './ReviewLog'

export type ReviewStores = LearnerStores & {
  readonly bandStarts: Pick<BandStartRepository, 'bandStartsOf'>
  readonly pendingReviews: PendingReviewRepository
  readonly reviewLog: ReviewLog
  readonly retainedLessons: RetainedLessonRepository
}
