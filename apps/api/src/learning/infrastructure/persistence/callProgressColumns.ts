import type { Call, Instant } from '@mygame/domain'
import type { calls } from './callTables'

type CallProgressColumns = Omit<
  typeof calls.$inferSelect,
  'id' | 'playerId' | 'storyId' | 'phraseWordIds' | 'answeredAt'
>

const noUsageColumns = {
  modelId: null,
  promptId: null,
  servedModel: null,
  promptTokens: null,
  cachedTokens: null,
  completionTokens: null,
}

const dateOf = (instant: Instant | undefined): Date | null =>
  instant === undefined ? null : new Date(instant.epochMilliseconds)

export const callProgressColumnsOf = (call: Call): CallProgressColumns => ({
  saidWordIds: [...call.saidWordIds],
  firstReplyAt: dateOf(call.firstReplyAt),
  finishedAt: dateOf(call.finishedAt),
  replyCount: call.replyCount,
  requestCount: call.requestCount,
  ...(call.usage ?? noUsageColumns),
  lastFailure: call.lastFailure ?? null,
})
