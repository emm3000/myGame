import type { Instant } from '#time/Instant'
import type {
  CountedRequest,
  FeedbackEnd,
  FeedbackRequest,
  FeedbackRequestId,
} from './FeedbackRequest'
import type { SentenceFeedback } from './SentenceFeedback'

export interface FeedbackRequests {
  answerFor(reading: string): Promise<SentenceFeedback | undefined>
  requestsAfter(since: Instant): Promise<ReadonlyArray<CountedRequest>>
  record(request: FeedbackRequest): Promise<void>
  recordEnd(requestId: FeedbackRequestId, end: FeedbackEnd): Promise<void>
}
