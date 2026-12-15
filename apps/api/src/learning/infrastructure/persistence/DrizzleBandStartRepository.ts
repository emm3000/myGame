import {
  allOk,
  type BandStart,
  type BandStartRepository,
  type DomainError,
  ok,
  type PlayerId,
  type Result,
} from '@mygame/domain'
import { asc, eq } from 'drizzle-orm'
import type { PostgresSession } from '#platform/infrastructure/persistence/connectPostgres'
import { bandStartFromRow } from './bandStartFromRow'
import { bandStarts } from './learningTables'

export class DrizzleBandStartRepository implements BandStartRepository {
  constructor(private readonly database: PostgresSession) {}

  async bandStartsOf(playerId: PlayerId): Promise<Result<ReadonlyArray<BandStart>, DomainError>> {
    const rows = await this.database
      .select({ band: bandStarts.band, startedAt: bandStarts.startedAt })
      .from(bandStarts)
      .where(eq(bandStarts.playerId, playerId))
      .orderBy(asc(bandStarts.band))
    return allOk(rows.map((row) => bandStartFromRow(row)))
  }

  async save(
    playerId: PlayerId,
    { band, startedAt }: BandStart,
  ): Promise<Result<void, DomainError>> {
    await this.database
      .insert(bandStarts)
      .values({ playerId, band, startedAt: new Date(startedAt.epochMilliseconds) })
      .onConflictDoNothing({ target: [bandStarts.playerId, bandStarts.band] })
    return ok(undefined)
  }
}
