import type { LearnerStores } from '../../domain/LearnerStores'
import type { RetainedLessonRepository } from '../../retention/domain/RetainedLessonRepository'
import type { PendingReviewRepository } from './PendingReviewRepository'
import type { ReviewLog } from './ReviewLog'

export type ReviewStores = LearnerStores & {
  readonly pendingReviews: PendingReviewRepository
  readonly reviewLog: ReviewLog
  readonly retainedLessons: RetainedLessonRepository
}
