import { type Call, type CallUsage, Instant } from '@mygame/domain'
import type { calls } from './callTables'

type CallRow = typeof calls.$inferSelect

const instantOf = (stored: Date): Instant => Instant.fromEpochMilliseconds(stored.getTime())

const usageFromRow = (row: CallRow): CallUsage | undefined => {
  const { modelId, promptId, servedModel, promptTokens, cachedTokens, completionTokens } = row
  if (
    modelId === null ||
    promptId === null ||
    servedModel === null ||
    promptTokens === null ||
    cachedTokens === null ||
    completionTokens === null
  ) {
    return undefined
  }
  return { modelId, promptId, servedModel, promptTokens, cachedTokens, completionTokens }
}

export const callFromRow = (row: CallRow): Call => ({
  id: row.id,
  playerId: row.playerId,
  storyId: row.storyId,
  phraseWordIds: row.phraseWordIds,
  saidWordIds: row.saidWordIds,
  answeredAt: instantOf(row.answeredAt),
  firstReplyAt: row.firstReplyAt === null ? undefined : instantOf(row.firstReplyAt),
  finishedAt: row.finishedAt === null ? undefined : instantOf(row.finishedAt),
  replyCount: row.replyCount,
  requestCount: row.requestCount,
  usage: usageFromRow(row),
  lastFailure: row.lastFailure ?? undefined,
})
