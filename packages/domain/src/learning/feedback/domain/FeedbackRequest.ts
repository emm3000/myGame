import type { WordId } from '#learning/domain/Lesson'
import type { PlayerId } from '#player/PlayerId'
import type { Instant } from '#time/Instant'
import type { FeedbackAnswer } from './FeedbackAnswer'

export type FeedbackRequestId = string

export type FeedbackRequest = {
  readonly id: FeedbackRequestId
  readonly playerId: PlayerId
  readonly wordId: WordId
  readonly sentence: string
  readonly reading: string
  readonly askedAt: Instant
}

export type CountedRequest = Pick<FeedbackRequest, 'playerId' | 'askedAt'>

export type FeedbackEnd =
  | { readonly kind: 'answered'; readonly answer: FeedbackAnswer }
  | { readonly kind: 'failed'; readonly failure: string }
