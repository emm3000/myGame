import type { Accounts } from '#account/domain/Accounts'
import type { CardRepository } from '../../domain/CardRepository'
import type { LearnerReader } from '../../overview/domain/LearnerReader'
import type { StartedBands } from './StartedBands'

export type LessonStartStores = {
  readonly accounts: Accounts
  readonly learners: LearnerReader
  readonly cards: CardRepository
  readonly startedBands: StartedBands
}
