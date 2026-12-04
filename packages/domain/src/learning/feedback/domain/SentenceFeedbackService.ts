import type { Result } from '#Result'
import type { FeedbackAnswer } from './FeedbackAnswer'

export type ServiceFailure = {
  readonly failure: string
}

export interface SentenceFeedbackService {
  ask(sentence: string): Promise<Result<FeedbackAnswer, ServiceFailure>>
}
