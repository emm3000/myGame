import type { TownReader, TownWithSchool } from '@mygame/domain'
import { type DomainError, ok, type PlayerId, type Result } from '@mygame/domain'
import { eq } from 'drizzle-orm'
import type { PostgresSession } from '#platform/infrastructure/persistence/connectPostgres'
import { aggregatedCardsOf, heldCardsOf } from './aggregatedCards'
import { aggregatedSeenTipsOf, seenTipsFrom } from './aggregatedSeenTips'
import { aggregatedTown } from './aggregatedTown'
import { instantFromColumn, townFromRow } from './townFromRow'
import { towns } from './townTables'

export class DrizzleTownReader implements TownReader {
  constructor(private readonly database: PostgresSession) {}

  async townWithSchoolOf(
    playerId: PlayerId,
  ): Promise<Result<TownWithSchool | undefined, DomainError>> {
    const [row] = await this.database
      .select({
        town: towns,
        ...aggregatedTown,
        cards: aggregatedCardsOf(towns.playerId),
        seenTips: aggregatedSeenTipsOf(towns.playerId),
      })
      .from(towns)
      .where(eq(towns.playerId, playerId))
    if (row === undefined) {
      return ok(undefined)
    }
    const town = townFromRow(row)
    if (!town.ok) {
      return town
    }
    const cards = heldCardsOf(row.cards, playerId)
    if (!cards.ok) {
      return cards
    }
    return ok({
      town: town.value,
      cards: cards.value,
      seenAt: instantFromColumn(row.town.seenAt) ?? undefined,
      seenTips: seenTipsFrom(row.seenTips),
    })
  }
}
