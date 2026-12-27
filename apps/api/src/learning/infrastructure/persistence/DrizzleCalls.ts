import {
  type Call,
  type CallId,
  type Calls,
  Instant,
  type PlayerId,
  type RepliedCall,
} from '@mygame/domain'
import { and, eq, gt, isNotNull, isNull, type SQL } from 'drizzle-orm'
import type { PostgresSession } from '#platform/infrastructure/persistence/connectPostgres'
import { callFromRow } from './callFromRow'
import { callProgressColumnsOf } from './callProgressColumns'
import { calls } from './callTables'

export class DrizzleCalls implements Calls {
  constructor(private readonly database: PostgresSession) {}

  async find(callId: CallId): Promise<Call | undefined> {
    const [found] = await this.database.select().from(calls).where(eq(calls.id, callId))
    return found === undefined ? undefined : callFromRow(found)
  }

  async repliedCallsAfter(since: Instant): Promise<ReadonlyArray<RepliedCall>> {
    return this.repliedCallsWhere(gt(calls.firstReplyAt, new Date(since.epochMilliseconds)))
  }

  async repliedCallsBy(playerId: PlayerId): Promise<ReadonlyArray<RepliedCall>> {
    return this.repliedCallsWhere(eq(calls.playerId, playerId))
  }

  async recordAnswered(call: Call): Promise<void> {
    await this.database
      .delete(calls)
      .where(and(eq(calls.playerId, call.playerId), isNull(calls.firstReplyAt)))
    await this.database.insert(calls).values({
      id: call.id,
      playerId: call.playerId,
      storyId: call.storyId,
      phraseWordIds: [...call.phraseWordIds],
      answeredAt: new Date(call.answeredAt.epochMilliseconds),
      ...callProgressColumnsOf(call),
    })
  }

  async recordProgress(call: Call): Promise<void> {
    await this.database.update(calls).set(callProgressColumnsOf(call)).where(eq(calls.id, call.id))
  }

  private async repliedCallsWhere(condition: SQL): Promise<ReadonlyArray<RepliedCall>> {
    const rows = await this.database
      .select({
        playerId: calls.playerId,
        phraseWordIds: calls.phraseWordIds,
        firstReplyAt: calls.firstReplyAt,
      })
      .from(calls)
      .where(and(condition, isNotNull(calls.firstReplyAt)))
    return rows.flatMap(({ firstReplyAt, ...call }) =>
      firstReplyAt === null
        ? []
        : [{ ...call, firstReplyAt: Instant.fromEpochMilliseconds(firstReplyAt.getTime()) }],
    )
  }
}
