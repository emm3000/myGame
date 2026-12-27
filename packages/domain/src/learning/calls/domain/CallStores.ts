import type { Accounts } from '#account/domain/Accounts'
import type { LearnerReader } from '../../overview/domain/LearnerReader'
import type { Calls } from './Calls'

export type CallStores = {
  readonly accounts: Accounts
  readonly learners: LearnerReader
  readonly calls: Calls
}
