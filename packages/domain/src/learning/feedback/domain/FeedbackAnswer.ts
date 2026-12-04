import type { SentenceFeedback } from './SentenceFeedback'

export type FeedbackAnswer = {
  readonly feedback: SentenceFeedback
  readonly modelId: string
  readonly promptId: string
  readonly servedModel: string
  readonly promptTokens: number
  readonly cachedTokens: number
  readonly completionTokens: number
}
