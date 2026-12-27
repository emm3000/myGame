import type { Accounts } from '#account/domain/Accounts'
import type { Calls } from './Calls'

export type CallStores = {
  readonly accounts: Accounts
  readonly calls: Calls
}
