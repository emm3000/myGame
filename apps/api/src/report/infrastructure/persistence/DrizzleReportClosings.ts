import { Instant, type PlayerId, type ReportClosings } from '@mygame/domain'
import { and, eq, isNotNull, sql } from 'drizzle-orm'
import { players } from '#account/infrastructure/persistence/accountTables'
import type { PostgresSession } from '#platform/infrastructure/persistence/connectPostgres'

export class DrizzleReportClosings implements ReportClosings {
  constructor(private readonly database: PostgresSession) {}

  async serve(playerId: PlayerId, at: Instant): Promise<void> {
    await this.database
      .update(players)
      .set({
        reportServedAt: sql`greatest(${players.reportServedAt}, ${new Date(at.epochMilliseconds)})`,
      })
      .where(eq(players.id, playerId))
  }

  async close(playerId: PlayerId, readAt?: Instant): Promise<void> {
    const seenAt =
      readAt === undefined
        ? players.reportServedAt
        : sql`least(${players.reportServedAt}, ${new Date(readAt.epochMilliseconds)})`
    await this.database
      .update(players)
      .set({ reportReadAt: sql`greatest(${players.reportReadAt}, ${seenAt})` })
      .where(and(eq(players.id, playerId), isNotNull(players.reportServedAt)))
  }

  async closedAt(playerId: PlayerId): Promise<Instant | undefined> {
    const [found] = await this.database
      .select({ readAt: players.reportReadAt })
      .from(players)
      .where(eq(players.id, playerId))
    return found === undefined ? undefined : Instant.fromEpochMilliseconds(found.readAt.getTime())
  }
}
