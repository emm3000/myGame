import type { AccountStores, FeedbackStores, LessonStartStores, TownStores } from '@mygame/domain'
import { DrizzleAccounts } from '#account/infrastructure/persistence/DrizzleAccounts'
import { DrizzleAccountTokens } from '#account/infrastructure/persistence/DrizzleAccountTokens'
import { DrizzleSessions } from '#account/infrastructure/persistence/DrizzleSessions'
import { DrizzleBandStartRepository } from '#learning/infrastructure/persistence/DrizzleBandStartRepository'
import { DrizzleCardRepository } from '#learning/infrastructure/persistence/DrizzleCardRepository'
import { DrizzleFeedbackRequests } from '#learning/infrastructure/persistence/DrizzleFeedbackRequests'
import { DrizzleLearnerReader } from '#learning/infrastructure/persistence/DrizzleLearnerReader'
import { DrizzlePendingReviewRepository } from '#learning/infrastructure/persistence/DrizzlePendingReviewRepository'
import { DrizzleRetainedLessonRepository } from '#learning/infrastructure/persistence/DrizzleRetainedLessonRepository'
import { DrizzleReviewLog } from '#learning/infrastructure/persistence/DrizzleReviewLog'
import { DrizzlePlacementRepository } from '#placement/infrastructure/persistence/DrizzlePlacementRepository'
import type { PostgresSession } from '#platform/infrastructure/persistence/connectPostgres'
import { DrizzleEarnedSkillRepository } from '#town/infrastructure/persistence/DrizzleEarnedSkillRepository'
import { DrizzleSeenTips } from '#town/infrastructure/persistence/DrizzleSeenTips'
import { DrizzleTownNews } from '#town/infrastructure/persistence/DrizzleTownNews'
import { DrizzleTownReader } from '#town/infrastructure/persistence/DrizzleTownReader'
import { DrizzleTownRepository } from '#town/infrastructure/persistence/DrizzleTownRepository'

export type ComposedStores = AccountStores & TownStores & FeedbackStores & LessonStartStores

export const composeStores = (transaction: PostgresSession): ComposedStores => ({
  accounts: new DrizzleAccounts(transaction),
  accountTokens: new DrizzleAccountTokens(transaction),
  sessions: new DrizzleSessions(transaction),
  cards: new DrizzleCardRepository(transaction),
  pendingReviews: new DrizzlePendingReviewRepository(transaction),
  reviewLog: new DrizzleReviewLog(transaction),
  towns: new DrizzleTownRepository(transaction, 'lockedForUpdate'),
  townsWithSchool: new DrizzleTownReader(transaction),
  townNews: new DrizzleTownNews(transaction),
  earnedSkills: new DrizzleEarnedSkillRepository(transaction),
  retainedLessons: new DrizzleRetainedLessonRepository(transaction),
  bandStarts: new DrizzleBandStartRepository(transaction),
  learners: new DrizzleLearnerReader(transaction),
  placements: new DrizzlePlacementRepository(transaction),
  seenTips: new DrizzleSeenTips(transaction),
  feedbackRequests: new DrizzleFeedbackRequests(transaction),
})
