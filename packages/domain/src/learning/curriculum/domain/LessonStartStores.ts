import type { Accounts } from '#account/domain/Accounts'
import type { CardRepository } from '../../domain/CardRepository'
import type { LearnerReader } from '../../overview/domain/LearnerReader'
import type { BandStartRepository } from './BandStartRepository'

export type LessonStartStores = {
  readonly accounts: Accounts
  readonly learners: LearnerReader
  readonly cards: CardRepository
  readonly bandStarts: BandStartRepository
}
