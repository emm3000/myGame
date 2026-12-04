import type { Instant } from '#time/Instant'
import type {
  CountedRequest,
  FeedbackEnd,
  FeedbackRequest,
  FeedbackRequestId,
} from '../domain/FeedbackRequest'
import type { FeedbackRequests } from '../domain/FeedbackRequests'
import type { SentenceFeedback } from '../domain/SentenceFeedback'

type StoredRequest = FeedbackRequest & {
  readonly end: FeedbackEnd | undefined
}

export class MemoryFeedbackRequests implements FeedbackRequests {
  private readonly requests: Array<StoredRequest> = []

  async answerFor(reading: string): Promise<SentenceFeedback | undefined> {
    const answered = this.requests.find(
      ({ end, ...request }) => request.reading === reading && end?.kind === 'answered',
    )
    return answered?.end?.kind === 'answered' ? answered.end.answer.feedback : undefined
  }

  async requestsAfter(since: Instant): Promise<ReadonlyArray<CountedRequest>> {
    return this.requests
      .filter(({ askedAt }) => askedAt.epochMilliseconds > since.epochMilliseconds)
      .map(({ playerId, askedAt }) => ({ playerId, askedAt }))
  }

  async record(request: FeedbackRequest): Promise<void> {
    this.requests.push({ ...request, end: undefined })
  }

  async recordEnd(requestId: FeedbackRequestId, end: FeedbackEnd): Promise<void> {
    const index = this.requests.findIndex(({ id }) => id === requestId)
    const stored = this.requests[index]
    if (stored !== undefined && stored.end === undefined) {
      this.requests[index] = { ...stored, end }
    }
  }

  ends(): ReadonlyArray<FeedbackEnd | undefined> {
    return this.requests.map(({ end }) => end)
  }
}
