import type { Accounts } from '#account/domain/Accounts'
import type { BandStartRepository } from '#learning/curriculum/domain/BandStartRepository'
import type { CardRepository } from '#learning/domain/CardRepository'
import type { RetainedLessonRepository } from '#learning/retention/domain/RetainedLessonRepository'
import type { PendingReviewRepository } from '#learning/reviews/domain/PendingReviewRepository'
import type { ReviewLog } from '#learning/reviews/domain/ReviewLog'
import type { PlacementRepository } from '#placement/domain/PlacementRepository'
import type { SeenTips } from '../guidance/domain/SeenTips'
import type { EarnedSkillRepository } from './EarnedSkillRepository'
import type { TownNews } from './TownNews'
import type { TownNewsReader } from './TownNewsReader'
import type { TownReader } from './TownReader'
import type { TownRepository } from './TownRepository'

export type TownStores = {
  readonly accounts: Accounts
  readonly towns: TownRepository
  readonly townsWithSchool: TownReader
  readonly townNews: TownNews & TownNewsReader
  readonly cards: CardRepository
  readonly pendingReviews: PendingReviewRepository
  readonly reviewLog: ReviewLog
  readonly earnedSkills: EarnedSkillRepository
  readonly retainedLessons: RetainedLessonRepository
  readonly bandStarts: BandStartRepository
  readonly placements: PlacementRepository
  readonly seenTips: SeenTips
}
