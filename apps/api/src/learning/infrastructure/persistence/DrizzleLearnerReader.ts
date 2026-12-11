import type { LearnerReader, StoredLearner } from '@mygame/domain'
import { type DomainError, err, ok, type PlayerId, type Result } from '@mygame/domain'
import { eq, sql } from 'drizzle-orm'
import { players } from '#account/infrastructure/persistence/accountTables'
import { storedScaffoldColumns } from '#account/infrastructure/persistence/storedScaffoldColumns'
import type { PostgresSession } from '#platform/infrastructure/persistence/connectPostgres'
import {
  aggregatedBandStartsOf,
  bandStartsFrom,
} from '#town/infrastructure/persistence/aggregatedBandStarts'
import { aggregatedCardsOf, heldCardsOf } from '#town/infrastructure/persistence/aggregatedCards'
import {
  aggregatedPlacementScoresOf,
  placementScoresFrom,
} from '#town/infrastructure/persistence/aggregatedPlacementScores'
import { retainedLessons } from './learningTables'

export class DrizzleLearnerReader implements LearnerReader {
  constructor(private readonly database: PostgresSession) {}

  async storedLearnerOf(playerId: PlayerId): Promise<Result<StoredLearner, DomainError>> {
    const [row] = await this.database
      .select({
        cards: aggregatedCardsOf(players.id),
        retainedLessonIds: sql<
          ReadonlyArray<string>
        >`coalesce((SELECT array_agg(${retainedLessons.lessonId} ORDER BY ${retainedLessons.lessonId} COLLATE "C") FROM ${retainedLessons} WHERE ${retainedLessons.playerId} = ${players.id}), '{}')`,
        bandStarts: aggregatedBandStartsOf(players.id),
        placementScores: aggregatedPlacementScoresOf(players.id),
        ...storedScaffoldColumns,
      })
      .from(players)
      .where(eq(players.id, playerId))
    if (row === undefined) {
      return err({ kind: 'AccountNotFound', playerId })
    }
    const cards = heldCardsOf(row.cards, playerId)
    if (!cards.ok) {
      return cards
    }
    const bandStarts = bandStartsFrom(row.bandStarts)
    if (!bandStarts.ok) {
      return bandStarts
    }
    const placementScores = placementScoresFrom(row.placementScores)
    if (!placementScores.ok) {
      return placementScores
    }
    return ok({
      cards: cards.value,
      retainedLessons: row.retainedLessonIds.map((lessonId) => ({ lessonId })),
      bandStarts: bandStarts.value,
      placementScores: placementScores.value,
      scaffold: row.scaffold,
      scaffoldVersion: row.scaffoldVersion,
    })
  }
}
