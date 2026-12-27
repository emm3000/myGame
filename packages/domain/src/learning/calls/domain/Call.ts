import type { PlayerId } from '#player/PlayerId'
import type { Instant } from '#time/Instant'
import type { WordId } from '../../domain/Lesson'

export type CallId = string

export type CallUsage = {
  readonly modelId: string
  readonly promptId: string
  readonly servedModel: string
  readonly promptTokens: number
  readonly cachedTokens: number
  readonly completionTokens: number
}

export type Call = {
  readonly id: CallId
  readonly playerId: PlayerId
  readonly storyId: string
  readonly phraseWordIds: ReadonlyArray<WordId>
  readonly saidWordIds: ReadonlyArray<WordId>
  readonly answeredAt: Instant
  readonly firstReplyAt: Instant | undefined
  readonly finishedAt: Instant | undefined
  readonly replyCount: number
  readonly requestCount: number
  readonly usage: CallUsage | undefined
  readonly lastFailure: string | undefined
}

export type RepliedCall = Pick<Call, 'playerId' | 'phraseWordIds'> & {
  readonly firstReplyAt: Instant
}
