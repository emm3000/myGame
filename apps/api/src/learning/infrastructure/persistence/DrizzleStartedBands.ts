import {
  type DomainError,
  ok,
  type PlayerId,
  type Result,
  type StartedBand,
  type StartedBands,
} from '@mygame/domain'
import { bandStarts } from '#holdout/infrastructure/persistence/holdoutTables'
import type { PostgresSession } from '#platform/infrastructure/persistence/connectPostgres'

export class DrizzleStartedBands implements StartedBands {
  constructor(private readonly database: PostgresSession) {}

  async save(
    playerId: PlayerId,
    { band, startedAt }: StartedBand,
  ): Promise<Result<void, DomainError>> {
    await this.database
      .insert(bandStarts)
      .values({ playerId, band, startedAt: new Date(startedAt.epochMilliseconds) })
      .onConflictDoNothing({ target: [bandStarts.playerId, bandStarts.band] })
    return ok(undefined)
  }
}
