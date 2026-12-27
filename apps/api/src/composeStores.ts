import type {
  AccountStores,
  CallStores,
  FeedbackStores,
  LessonStartStores,
  PlacementStores,
  ReviewStores,
} from '@mygame/domain'
import { DrizzleAccounts } from '#account/infrastructure/persistence/DrizzleAccounts'
import { DrizzleAccountTokens } from '#account/infrastructure/persistence/DrizzleAccountTokens'
import { DrizzleSessions } from '#account/infrastructure/persistence/DrizzleSessions'
import { DrizzleBandStartRepository } from '#learning/infrastructure/persistence/DrizzleBandStartRepository'
import { DrizzleCalls } from '#learning/infrastructure/persistence/DrizzleCalls'
import { DrizzleCardRepository } from '#learning/infrastructure/persistence/DrizzleCardRepository'
import { DrizzleFeedbackRequests } from '#learning/infrastructure/persistence/DrizzleFeedbackRequests'
import { DrizzleLearnerReader } from '#learning/infrastructure/persistence/DrizzleLearnerReader'
import { DrizzlePendingReviewRepository } from '#learning/infrastructure/persistence/DrizzlePendingReviewRepository'
import { DrizzleRetainedLessonRepository } from '#learning/infrastructure/persistence/DrizzleRetainedLessonRepository'
import { DrizzleReviewLog } from '#learning/infrastructure/persistence/DrizzleReviewLog'
import { DrizzlePlacementRepository } from '#placement/infrastructure/persistence/DrizzlePlacementRepository'
import type { PostgresSession } from '#platform/infrastructure/persistence/connectPostgres'

export type ComposedStores = AccountStores &
  CallStores &
  FeedbackStores &
  LessonStartStores &
  PlacementStores &
  ReviewStores

export const composeStores = (transaction: PostgresSession): ComposedStores => ({
  accounts: new DrizzleAccounts(transaction),
  accountTokens: new DrizzleAccountTokens(transaction),
  sessions: new DrizzleSessions(transaction),
  cards: new DrizzleCardRepository(transaction),
  pendingReviews: new DrizzlePendingReviewRepository(transaction),
  reviewLog: new DrizzleReviewLog(transaction),
  retainedLessons: new DrizzleRetainedLessonRepository(transaction),
  bandStarts: new DrizzleBandStartRepository(transaction),
  learners: new DrizzleLearnerReader(transaction),
  placements: new DrizzlePlacementRepository(transaction),
  feedbackRequests: new DrizzleFeedbackRequests(transaction),
  calls: new DrizzleCalls(transaction),
})
