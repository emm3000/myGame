import type { Accounts } from '#account/domain/Accounts'
import type { FeedbackRequests } from './FeedbackRequests'

export type FeedbackStores = {
  readonly accounts: Accounts
  readonly feedbackRequests: FeedbackRequests
}
